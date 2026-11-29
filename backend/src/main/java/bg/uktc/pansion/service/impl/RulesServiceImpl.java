package bg.uktc.pansion.service.impl;

import bg.uktc.pansion.domain.entity.DormRules;
import bg.uktc.pansion.domain.entity.RulesAcknowledgement;
import bg.uktc.pansion.domain.entity.User;
import bg.uktc.pansion.domain.enums.Role;
import bg.uktc.pansion.exception.BadRequestException;
import bg.uktc.pansion.exception.ForbiddenException;
import bg.uktc.pansion.repository.DormRulesRepository;
import bg.uktc.pansion.repository.RulesAcknowledgementRepository;
import bg.uktc.pansion.repository.UserRepository;
import bg.uktc.pansion.service.RulesService;
import bg.uktc.pansion.service.RulesView;
import bg.uktc.pansion.service.UserService;
import bg.uktc.pansion.service.support.DisciplineRules;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class RulesServiceImpl implements RulesService {

    static final int MAX_LENGTH = 20000;

    private final DormRulesRepository rulesRepository;
    private final RulesAcknowledgementRepository acknowledgements;
    private final UserRepository userRepository;
    private final UserService userService;
    private final DisciplineRules disciplineRules;

    public RulesServiceImpl(DormRulesRepository rulesRepository,
                            RulesAcknowledgementRepository acknowledgements,
                            UserRepository userRepository,
                            UserService userService,
                            DisciplineRules disciplineRules) {
        this.rulesRepository = rulesRepository;
        this.acknowledgements = acknowledgements;
        this.userRepository = userRepository;
        this.userService = userService;
        this.disciplineRules = disciplineRules;
    }

    @Override
    @Transactional(readOnly = true)
    public RulesView current(Long userId) {
        return view(userService.getCurrentUser(userId));
    }

    @Override
    @Transactional
    public RulesView update(Long adminId, String body) {
        User admin = userService.getCurrentUser(adminId);
        if (admin.getRole() != Role.ADMIN) {
            throw new ForbiddenException("Само администраторът редактира правилата.");
        }
        String text = body == null ? "" : body.trim();
        if (text.isEmpty()) {
            throw new BadRequestException("Правилата не може да са празни.");
        }
        if (text.length() > MAX_LENGTH) {
            throw new BadRequestException("Текстът е твърде дълъг.");
        }
        rulesRepository.save(new DormRules(text, admin));
        return view(admin);
    }

    @Override
    @Transactional
    public RulesView acknowledge(Long studentId) {
        User student = userService.getCurrentUser(studentId);
        if (student.getRole() != Role.STUDENT) {
            throw new ForbiddenException("Правилата се потвърждават от учениците.");
        }
        DormRules rules = currentRules();
        if (rules == null) {
            throw new BadRequestException("Все още няма публикувани правила.");
        }
        if (!acknowledgements.existsByRulesIdAndUserId(rules.getId(), student.getId())) {
            acknowledgements.save(new RulesAcknowledgement(rules, student));
        }
        return view(student);
    }

    private RulesView view(User user) {
        DormRules rules = currentRules();
        if (rules == null) {
            return new RulesView(null, false, null, null, null);
        }
        boolean acknowledged = acknowledgements.existsByRulesIdAndUserId(rules.getId(), user.getId());
        if (user.getRole() != Role.ADMIN && user.getRole() != Role.COUNSELOR) {
            return new RulesView(rules, acknowledged, null, null, null);
        }
        Set<Long> confirmed = new HashSet<>(acknowledgements.findUserIdsForRules(rules.getId()));
        List<User> students = userRepository.findStudentsByDormitory(
                disciplineRules.scope(user.getRole(), user.getDormitory()));
        List<User> missing = students.stream().filter(s -> !confirmed.contains(s.getId())).toList();
        return new RulesView(rules, acknowledged, students.size() - missing.size(), students.size(), missing);
    }

    private DormRules currentRules() {
        List<DormRules> all = rulesRepository.findAllNewestFirst();
        return all.isEmpty() ? null : all.get(0);
    }
}
