package bg.uktc.pansion.service.impl;

import bg.uktc.pansion.domain.entity.Announcement;
import bg.uktc.pansion.domain.entity.User;
import bg.uktc.pansion.domain.enums.Role;
import bg.uktc.pansion.exception.BadRequestException;
import bg.uktc.pansion.exception.ForbiddenException;
import bg.uktc.pansion.exception.NotFoundException;
import bg.uktc.pansion.notification.event.AnnouncementPublishedEvent;
import bg.uktc.pansion.repository.AnnouncementRepository;
import bg.uktc.pansion.repository.UserRepository;
import bg.uktc.pansion.service.AnnouncementService;
import bg.uktc.pansion.service.UserService;
import bg.uktc.pansion.service.command.AnnouncementCommand;
import bg.uktc.pansion.service.support.AnnouncementPolicy;
import bg.uktc.pansion.service.support.DateTimeService;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

@Service
public class AnnouncementServiceImpl implements AnnouncementService {

    static final int MAX_TITLE_LENGTH = 120;
    static final int MAX_BODY_LENGTH = 2000;

    private final AnnouncementRepository announcementRepository;
    private final UserRepository userRepository;
    private final UserService userService;
    private final AnnouncementPolicy policy;
    private final DateTimeService dateTime;
    private final Clock clock;
    private final ApplicationEventPublisher events;

    public AnnouncementServiceImpl(AnnouncementRepository announcementRepository,
                                   UserRepository userRepository,
                                   UserService userService,
                                   AnnouncementPolicy policy,
                                   DateTimeService dateTime,
                                   Clock clock,
                                   ApplicationEventPublisher events) {
        this.announcementRepository = announcementRepository;
        this.userRepository = userRepository;
        this.userService = userService;
        this.policy = policy;
        this.dateTime = dateTime;
        this.clock = clock;
        this.events = events;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Announcement> listVisible(Long userId) {
        User user = userService.getCurrentUser(userId);
        return announcementRepository.findVisible(user.getDormitory(), LocalDate.now(clock));
    }

    @Override
    @Transactional(readOnly = true)
    public List<Announcement> listManaged(Long userId) {
        User user = userService.getCurrentUser(userId);
        if (user.getRole() == Role.ADMIN) {
            return announcementRepository.findAllWithAuthor();
        }
        if (user.getRole() == null || !user.getRole().canPostAnnouncements()) {
            return List.of();
        }
        return announcementRepository.findByAuthor(user.getId());
    }

    @Override
    @Transactional
    public Announcement create(Long userId, AnnouncementCommand command) {
        User author = userService.getCurrentUser(userId);
        var target = policy.resolveTarget(author.getRole(), author.getDormitory(), command.dormitory());
        String title = clean(command.title());
        String body = clean(command.body());
        validate(title, body, command.visibleUntil());

        Announcement saved = announcementRepository.save(new Announcement(
                title, body, target, command.important(), command.visibleUntil(), command.sendEmail(), author));

        if (command.sendEmail()) {
            List<String> recipients = userRepository.findEmailsForAudience(target).stream()
                    .filter(email -> !email.equalsIgnoreCase(author.getEmail()))
                    .toList();
            events.publishEvent(new AnnouncementPublishedEvent(
                    title, body, command.important(), author.getFullName(), recipients));
        }
        return saved;
    }

    @Override
    @Transactional
    public Announcement update(Long userId, Long announcementId, AnnouncementCommand command) {
        User actor = userService.getCurrentUser(userId);
        Announcement announcement = requireModifiable(actor, announcementId);
        var target = policy.resolveTarget(actor.getRole(), actor.getDormitory(), command.dormitory());
        String title = clean(command.title());
        String body = clean(command.body());
        validate(title, body, command.visibleUntil());

        announcement.update(title, body, target, command.important(), command.visibleUntil(), dateTime.now());
        return announcementRepository.save(announcement);
    }

    @Override
    @Transactional
    public void delete(Long userId, Long announcementId) {
        User actor = userService.getCurrentUser(userId);
        announcementRepository.delete(requireModifiable(actor, announcementId));
    }

    private Announcement requireModifiable(User actor, Long announcementId) {
        Announcement announcement = announcementRepository.findByIdWithAuthor(announcementId)
                .orElseThrow(() -> new NotFoundException("Съобщението не е намерено."));
        Long authorId = announcement.getAuthor() == null ? null : announcement.getAuthor().getId();
        if (!policy.canModify(actor.getRole(), actor.getId(), authorId)) {
            throw new ForbiddenException("Можете да променяте само своите съобщения.");
        }
        return announcement;
    }

    private void validate(String title, String body, LocalDate visibleUntil) {
        if (title.isEmpty()) {
            throw new BadRequestException("Заглавието е задължително.");
        }
        if (title.length() > MAX_TITLE_LENGTH) {
            throw new BadRequestException("Заглавието е твърде дълго (до " + MAX_TITLE_LENGTH + " символа).");
        }
        if (body.isEmpty()) {
            throw new BadRequestException("Текстът е задължителен.");
        }
        if (body.length() > MAX_BODY_LENGTH) {
            throw new BadRequestException("Текстът е твърде дълъг (до " + MAX_BODY_LENGTH + " символа).");
        }
        if (visibleUntil != null && visibleUntil.isBefore(LocalDate.now(clock))) {
            throw new BadRequestException("Датата \"Показвай до\" не може да е в миналото.");
        }
    }

    private static String clean(String value) {
        return value == null ? "" : value.trim();
    }
}
