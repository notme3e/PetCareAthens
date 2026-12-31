package gr.hua.dit.petCareAthens.core.service.impl;

import gr.hua.dit.petCareAthens.core.model.*;
import gr.hua.dit.petCareAthens.core.repository.AppointmentRepository;
import gr.hua.dit.petCareAthens.core.repository.PersonRepository;
import gr.hua.dit.petCareAthens.core.repository.PetRepository;
import gr.hua.dit.petCareAthens.core.security.CurrentUser;
import gr.hua.dit.petCareAthens.core.security.CurrentUserProvider;
import gr.hua.dit.petCareAthens.core.service.AppointmentService;
import gr.hua.dit.petCareAthens.core.service.mapper.AppointmentMapper;
import gr.hua.dit.petCareAthens.core.service.model.AppointmentView;
import gr.hua.dit.petCareAthens.core.service.model.CompleteAppointmentRequest;
import gr.hua.dit.petCareAthens.core.service.model.OpenAppointmentRequest;
import gr.hua.dit.petCareAthens.core.service.model.StartAppointmentRequest;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.nio.file.AccessDeniedException;
import java.time.Instant;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.Set;

@Service
@Validated
@Transactional
public class AppointmentServiceImpl implements AppointmentService {

    private static final Set<AppointmentStatus> ACTIVE = Set.of(AppointmentStatus.QUEUED, AppointmentStatus.SCHEDULED);
    private final AppointmentMapper appointmentMapper;
    private final AppointmentRepository appointmentRepository;
    private final PersonRepository personRepository;
    private final PetRepository petRepository;
    private final CurrentUserProvider currentUserProvider;
    private final ApplicationEventPublisher events;

    public AppointmentServiceImpl(final AppointmentMapper appointmentMapper,
                                  final AppointmentRepository appointmentRepository,
                                  final PersonRepository personRepository,
                                  final PetRepository petRepository,
                                  final CurrentUserProvider currentUserProvider,
                                  final ApplicationEventPublisher events){
        this.appointmentMapper = appointmentMapper;
        this.appointmentRepository = appointmentRepository;
        this.personRepository = personRepository;
        this.petRepository = petRepository;
        this.currentUserProvider = currentUserProvider;
        this.events = events;
    }

    private CurrentUser currentUser(){
        try{
            return this.currentUserProvider.requireCurrentUser();
        }catch(AccessDeniedException e){
            throw new SecurityException("Unauthenticated", e);
        }
    }

    @Override
    public Optional<AppointmentView> getAppointment(Long id) {
        if(id == null) throw new NullPointerException();
        if(id <= 0) throw  new IllegalArgumentException();

        final CurrentUser currentUser = currentUser();
        final Appointment appointment = this.appointmentRepository.findById(id).orElse(null);
        if(appointment == null) return Optional.empty();

        final long appointmentPersonId;
         if(currentUser.type() == PersonType.VET){
           appointmentPersonId = appointment.getVet().getId();
         }else if(currentUser.type() == PersonType.OWNER){
           appointmentPersonId = appointment.getOwner().getId();
         }else{
           throw new SecurityException("unsupported persontype");
         }
         if(currentUser.id() != appointmentPersonId){
           return Optional.empty();
        }

        final AppointmentView appointmentView = this.appointmentMapper.convertAppointmentToAppointmentView(appointment);
        return Optional.of(appointmentView);
    }

    @Override
    public List<AppointmentView> getAppointments() {
        final CurrentUser currentUser = currentUser();
        final List<Appointment> appointmentList;
        if(currentUser.type() == PersonType.VET){
            appointmentList = this.appointmentRepository.findAllByVetId(currentUser.id());
        }else if(currentUser.type() == PersonType.OWNER){
            appointmentList = this.appointmentRepository.findAllByOwnerId(currentUser.id());
        }else{
            throw new SecurityException("unsupported persontype");
        }

        return appointmentList.stream().map(this.appointmentMapper::convertAppointmentToAppointmentView).toList();
    }

    @Override
    public AppointmentView openAppointment(OpenAppointmentRequest openAppointmentRequest, boolean notify) {
        if(openAppointmentRequest == null) throw new NullPointerException();

        final long ownerId = openAppointmentRequest.ownerId();
        final long vetId = openAppointmentRequest.vetId();
        final long petId = openAppointmentRequest.petId();
        final String reasonForAppointment = openAppointmentRequest.reasonForAppointment();

        final CurrentUser currentUser = currentUser();
        if(currentUser.type() != PersonType.OWNER){
            throw new SecurityException("owner type required");
        }
        if(currentUser.id() != ownerId){
            throw new SecurityException("authenticated owner does not match the appointment's ownerId");
        }

        final Person owner = this.personRepository.lockById(ownerId)
                .orElseThrow(() -> new IllegalArgumentException("owner not found"));
        final Person vet = this.personRepository.findById(vetId)
                .orElseThrow(() -> new IllegalArgumentException("vet not found"));
        final Pet pet = this.petRepository.findByIdAndOwner_id(petId, ownerId)
                .orElseThrow(() -> new IllegalArgumentException("pet not found"));

        if(owner.getPersonType() != PersonType.OWNER){
            throw new IllegalArgumentException("ownerId must refer to an owner");
        }
        if(vet.getPersonType() != PersonType.VET){
            throw new IllegalArgumentException("vetId must refer to a vet");
        }
        if(pet.getOwner().getPersonType() != PersonType.OWNER){
            throw new IllegalArgumentException("pet's ownerId must refer to an owner");
        }

        if(this.appointmentRepository.existsByOwnerIdAndVetIdAndPetIdAndStatusIn(ownerId, vetId, petId, ACTIVE)){
            throw new AppointmentConflictException("owner already has an active appointment with this vet for this pet");
        }

        final long activeCount = this.appointmentRepository.countByOwnerIdAndStatusIn(ownerId, ACTIVE);
        if(activeCount >= 5){
            throw new AppointmentConflictException("owner has reached the limit of 5 active appointments");
        }

        Appointment appointment = new Appointment();
        appointment.setOwner(owner);
        appointment.setVet(vet);
        appointment.setPet(pet);
        appointment.setStatus(AppointmentStatus.QUEUED);
        appointment.setReasonForAppointment(reasonForAppointment);
        appointment.setQueuedAt(Instant.now());
        appointment = this.appointmentRepository.save(appointment);

        final AppointmentView appointmentView = this.appointmentMapper.convertAppointmentToAppointmentView(appointment);

        //notify not implemented yet

        return appointmentView;

    }

    @Override
    public AppointmentView openAppointment(final OpenAppointmentRequest request) {
        return openAppointment(request, true);
    }

    @Override
    public AppointmentView startAppointment(StartAppointmentRequest startAppointmentRequest) {
        if(startAppointmentRequest == null) throw new NullPointerException();
        final long appointmentId = startAppointmentRequest.id();

        final Appointment appointment = assignedAppointment(appointmentId);

        if(appointment.getStatus() != AppointmentStatus.QUEUED) throw new AppointmentConflictException("only QUEUED appointments can be started");

        appointment.setStatus(AppointmentStatus.SCHEDULED);
        //appointment.setInProgressAt(Instant.now()); //not implemented yet

        final Appointment savedAppointment = this.appointmentRepository.save(appointment);
        final AppointmentView appointmentView = this.appointmentMapper.convertAppointmentToAppointmentView(savedAppointment);
        return  appointmentView;
    }


    @Override
    public AppointmentView completeAppointment(CompleteAppointmentRequest completeAppointmentRequest) {
        if(completeAppointmentRequest == null) throw new NullPointerException();

        final long appointmentId = completeAppointmentRequest.id();
        final String vetNotes = completeAppointmentRequest.vetNotes();
        final Appointment appointment = assignedAppointment(appointmentId);
        if(appointment.getStatus() != AppointmentStatus.SCHEDULED){
            throw new AppointmentConflictException("only SCHEDULED appointments can be completed");
        }

        appointment.setStatus(AppointmentStatus.COMPLETED);
        appointment.setVetNotes(vetNotes);
        appointment.setCompletedAt(Instant.now());

        final Appointment savedAppointment = this.appointmentRepository.save(appointment);
        final AppointmentView appointmentView = this.appointmentMapper.convertAppointmentToAppointmentView(savedAppointment);

        //notify not implemented yet

        return appointmentView;
    }

    private Appointment assignedAppointment(long appointmentId){
        final Appointment appointment = this.appointmentRepository.lockById(appointmentId).orElseThrow(() -> new NoSuchElementException("appointment not found"));

        final long vetId = appointment.getVet().getId();


        final CurrentUser currentUser = currentUser();
        if(currentUser.type() != PersonType.VET){
            throw new SecurityException("vet type required");
        }
        if(currentUser.id() != vetId){
            throw new NoSuchElementException("appointment not found");
        }

        return appointment;
    }
}
