package bg.uktc.pansion.service.impl;

import bg.uktc.pansion.domain.entity.Announcement;
import bg.uktc.pansion.domain.entity.CleanupSession;
import bg.uktc.pansion.domain.entity.DisciplinePenalty;
import bg.uktc.pansion.domain.entity.DormRules;
import bg.uktc.pansion.domain.entity.Evacuation;
import bg.uktc.pansion.domain.entity.EvacuationMark;
import bg.uktc.pansion.domain.entity.KitchenRequest;
import bg.uktc.pansion.domain.entity.NoiseReport;
import bg.uktc.pansion.domain.entity.RepairRequest;
import bg.uktc.pansion.domain.entity.RoomInspection;
import bg.uktc.pansion.domain.entity.RulesAcknowledgement;
import bg.uktc.pansion.domain.entity.SickDay;
import bg.uktc.pansion.domain.entity.SosAlert;
import bg.uktc.pansion.domain.entity.StudentStatus;
import bg.uktc.pansion.domain.entity.User;
import bg.uktc.pansion.domain.entity.Visit;
import bg.uktc.pansion.domain.enums.CleanupStatus;
import bg.uktc.pansion.domain.enums.Dormitory;
import bg.uktc.pansion.domain.enums.InspectionPart;
import bg.uktc.pansion.domain.enums.InspectionRating;
import bg.uktc.pansion.domain.enums.KitchenDevice;
import bg.uktc.pansion.domain.enums.PenaltyReason;
import bg.uktc.pansion.domain.enums.RepairCategory;
import bg.uktc.pansion.domain.enums.RepairStatus;
import bg.uktc.pansion.domain.enums.Role;
import bg.uktc.pansion.domain.enums.SosCategory;
import bg.uktc.pansion.domain.enums.VisitStatus;
import bg.uktc.pansion.exception.BadRequestException;
import bg.uktc.pansion.exception.ForbiddenException;
import bg.uktc.pansion.service.UserService;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

/**
 * Demo mode: fills the system with realistic data for presentations, and removes it again.
 * Every demo account has an email ending in {@value #DOMAIN}, and everything else demo mode creates
 * belongs to (or was made by) one of those accounts, so clearing never touches real data.
 * The whole feature can be hidden with DEMO_MODE_ALLOWED=false.
 */
@Service
public class DemoDataService {

    public static final String DOMAIN = "@demo.uktc";
    public static final String PASSWORD = "Demo-Uktc2026";
    static final int HISTORY_DAYS = 14;

    private static final String[] MALE = {"Иван", "Георги", "Димитър", "Николай", "Петър", "Мартин", "Александър", "Стефан", "Даниел", "Калоян", "Виктор", "Борис", "Кристиан", "Тодор", "Симеон", "Йордан", "Радослав", "Емил", "Филип", "Ангел"};
    private static final String[] FEMALE = {"Мария", "Елена", "Виктория", "Никол", "Гергана", "Десислава", "Рая", "Йоана", "Симона", "Теодора", "Габриела", "Ива", "Цветелина", "Радина", "Божидара", "Ралица", "Кристина", "Михаела", "Сияна", "Катерина"};
    private static final String[] SURNAMES = {"Иванов", "Георгиев", "Димитров", "Петров", "Николов", "Стоянов", "Тодоров", "Христов", "Ангелов", "Маринов", "Костов", "Илиев", "Атанасов", "Колев", "Михайлов", "Василев", "Йорданов", "Попов", "Русев", "Павлов"};
    private static final String[] LATIN_MALE = {"ivan", "georgi", "dimitar", "nikolay", "petar", "martin", "aleksandar", "stefan", "daniel", "kaloyan", "viktor", "boris", "kristian", "todor", "simeon", "yordan", "radoslav", "emil", "filip", "angel"};
    private static final String[] LATIN_FEMALE = {"maria", "elena", "viktoria", "nikol", "gergana", "desislava", "raya", "yoana", "simona", "teodora", "gabriela", "iva", "tsvetelina", "radina", "bozhidara", "ralitsa", "kristina", "mihaela", "siyana", "katerina"};
    private static final String[] LATIN_SURNAMES = {"ivanov", "georgiev", "dimitrov", "petrov", "nikolov", "stoyanov", "todorov", "hristov", "angelov", "marinov", "kostov", "iliev", "atanasov", "kolev", "mihaylov", "vasilev", "yordanov", "popov", "rusev", "pavlov"};

    /** Apartments of Общежитие 1 that get students (two each: one in М, one in Г). */
    private static final String[] DORM_ONE_UNITS = {"104", "107", "110", "113", "202", "205", "209", "211", "214", "215", "217", "305", "308", "311", "316", "402", "407"};
    private static final String[] DORM_TWO_UNITS = {"101", "102", "103"};

    @PersistenceContext
    private EntityManager em;

    private final UserService userService;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;
    private final ZoneId zone;
    private final boolean allowed;

    public DemoDataService(UserService userService,
                           PasswordEncoder passwordEncoder,
                           Clock clock,
                           ZoneId applicationZone,
                           @Value("${DEMO_MODE_ALLOWED:true}") boolean allowed) {
        this.userService = userService;
        this.passwordEncoder = passwordEncoder;
        this.clock = clock;
        this.zone = applicationZone;
        this.allowed = allowed;
    }

    public boolean isAllowed() {
        return allowed;
    }

    @Transactional(readOnly = true)
    public boolean isActive() {
        Long count = em.createQuery("select count(u) from User u where u.email like :domain", Long.class)
                .setParameter("domain", "%" + DOMAIN)
                .getSingleResult();
        return count != null && count > 0;
    }

    /** The demo accounts to show the jury (staff plus a few students), ordered by role. */
    @Transactional(readOnly = true)
    public List<User> showcaseAccounts() {
        List<User> staff = em.createQuery("select u from User u where u.email like :domain and u.role <> :student order by u.role, u.email", User.class)
                .setParameter("domain", "%" + DOMAIN)
                .setParameter("student", Role.STUDENT)
                .getResultList();
        List<User> students = em.createQuery("select u from User u where u.email like :domain and u.role = :student order by u.room", User.class)
                .setParameter("domain", "%" + DOMAIN)
                .setParameter("student", Role.STUDENT)
                .setMaxResults(3)
                .getResultList();
        List<User> all = new ArrayList<>(staff);
        all.addAll(students);
        return all;
    }

    // =====================================================================================
    // Clear
    // =====================================================================================

    @Transactional
    public void clear(Long adminId) {
        requireAdmin(adminId);
        String demo = "(select id from users where email like '%" + DOMAIN + "')";
        // Rows that would otherwise outlive the demo accounts (their links are SET NULL).
        native_("delete from room_inspections where inspector_id in " + demo);
        native_("delete from evacuations where started_by in " + demo);
        native_("delete from dorm_rules where updated_by in " + demo);
        native_("delete from announcements where author_id in " + demo);
        native_("delete from noise_reports where reporter_id in " + demo);
        native_("delete from discipline_penalties where given_by in " + demo);
        native_("delete from email_notifications where recipient_email like '%" + DOMAIN + "'");
        native_("delete from login_attempts where email like '%" + DOMAIN + "'");
        // Everything owned by a demo student goes with the account (ON DELETE CASCADE).
        native_("delete from users where email like '%" + DOMAIN + "'");
    }

    private void native_(String sql) {
        em.createNativeQuery(sql).executeUpdate();
    }

    // =====================================================================================
    // Load
    // =====================================================================================

    @Transactional
    public void load(Long adminId) {
        requireAdmin(adminId);
        if (isActive()) {
            throw new BadRequestException("Демо данните вече са заредени.");
        }
        Random random = new Random(2026);
        Instant now = clock.instant();
        LocalDate today = LocalDate.ofInstant(now, zone);
        String hash = passwordEncoder.encode(PASSWORD);

        // --- staff ---------------------------------------------------------------------
        User counselorOne = user("Мария Иванова", "vazpitatel1", hash, Role.COUNSELOR, Dormitory.ONE, null);
        User counselorTwo = user("Георги Петров", "vazpitatel2", hash, Role.COUNSELOR, Dormitory.TWO, null);
        User maintenance = user("Иван Стоянов", "maistor", hash, Role.MAINTENANCE, null, null);

        // --- students ------------------------------------------------------------------
        List<User> students = new ArrayList<>();
        int n = 0;
        for (String unit : DORM_ONE_UNITS) {
            students.add(student(n++, unit + "М", Dormitory.ONE, hash));
            students.add(student(n++, unit + "Г", Dormitory.ONE, hash));
        }
        for (String unit : DORM_TWO_UNITS) {
            students.add(student(n++, unit + "М", Dormitory.TWO, hash));
            students.add(student(n++, unit + "Г", Dormitory.TWO, hash));
        }
        em.flush();

        LocalDate first = today.minusDays(HISTORY_DAYS);

        // --- sign-ins and weekends at home ---------------------------------------------
        List<User> pendingNow = List.of(students.get(5), students.get(12));
        for (User s : students) {
            User counselor = s.getDormitory() == Dormitory.ONE ? counselorOne : counselorTwo;
            Instant arrival = at(first, 8, random.nextInt(50));
            if (arrival.isBefore(now)) {
                StudentStatus in = StudentStatus.enrolled(s);
                em.persist(in);
                em.flush();
                backdate("student_status", "timestamp", in.getId(), arrival);
            }
            boolean staysWeekends = random.nextInt(10) < 3;
            for (LocalDate day = first; !day.isAfter(today); day = day.plusDays(1)) {
                if (day.getDayOfWeek() == DayOfWeek.FRIDAY && !staysWeekends) {
                    Instant leave = at(day, 14, 30 + random.nextInt(60));
                    Instant approve = leave.plus(10 + random.nextInt(30), ChronoUnit.MINUTES);
                    if (approve.isAfter(now)) {
                        continue;
                    }
                    StudentStatus out = StudentStatus.unenrollmentRequest(s, "Вкъщи", null);
                    out.approve(counselor, null, approve);
                    em.persist(out);
                    em.flush();
                    backdate("student_status", "timestamp", out.getId(), leave);
                    Instant back = at(day.plusDays(2), 18, random.nextInt(180));
                    if (back.isBefore(now)) {
                        StudentStatus in = StudentStatus.enrolled(s);
                        em.persist(in);
                        em.flush();
                        backdate("student_status", "timestamp", in.getId(), back);
                    }
                }
            }
        }
        for (User s : pendingNow) {
            StudentStatus out = StudentStatus.unenrollmentRequest(s, "При баба в Ботевград", null);
            em.persist(out);
            em.flush();
            backdate("student_status", "timestamp", out.getId(), now.minus(40, ChronoUnit.MINUTES));
        }

        // --- room inspections ------------------------------------------------------------
        Map<String, List<User>> byUnit = new LinkedHashMap<>();
        for (User s : students) {
            byUnit.computeIfAbsent(s.getDormitory().getValue() + "|" + s.getRoom().substring(0, 3), k -> new ArrayList<>()).add(s);
        }
        String repeatOffender = "1|214";
        boolean inspectToday = now.isAfter(at(today, 17, 0));
        for (LocalDate day = first; !day.isAfter(today); day = day.plusDays(1)) {
            if (day.getDayOfWeek() == DayOfWeek.SATURDAY || day.getDayOfWeek() == DayOfWeek.SUNDAY) {
                continue;
            }
            if (day.equals(today) && !inspectToday) {
                continue;
            }
            int index = 0;
            for (String key : byUnit.keySet()) {
                index++;
                if (day.equals(today) && index % 3 == 0) {
                    continue; // leave some for the counselor to do today
                }
                String[] parts = key.split("\\|");
                Dormitory dorm = Dormitory.fromValue(parts[0]);
                Map<InspectionPart, InspectionRating> ratings = new EnumMap<>(InspectionPart.class);
                Map<InspectionPart, String> notes = new EnumMap<>(InspectionPart.class);
                boolean recentDays = day.isAfter(today.minusDays(7));
                for (InspectionPart part : InspectionPart.values()) {
                    int roll = random.nextInt(100);
                    InspectionRating rating = roll < 70 ? InspectionRating.CLEAN : roll < 94 ? InspectionRating.OK : InspectionRating.DIRTY;
                    ratings.put(part, rating);
                }
                if (key.equals(repeatOffender) && recentDays && random.nextInt(10) < 7) {
                    ratings.put(InspectionPart.BATHROOM, InspectionRating.DIRTY);
                    notes.put(InspectionPart.BATHROOM, "мокри кърпи по пода");
                }
                boolean passed = ratings.values().stream().noneMatch(r -> r == InspectionRating.DIRTY);
                if (!passed && !notes.containsKey(InspectionPart.CORRIDOR) && ratings.get(InspectionPart.CORRIDOR) == InspectionRating.DIRTY) {
                    notes.put(InspectionPart.CORRIDOR, "обувки и дрехи по пода");
                }
                Instant when = at(day, 16, 20 + random.nextInt(90));
                if (when.isAfter(now)) {
                    when = now.minus(5, ChronoUnit.MINUTES);
                }
                RoomInspection inspection = new RoomInspection(dorm, parts[1], day);
                inspection.record(ratings, notes, passed, false, dorm == Dormitory.ONE ? counselorOne : counselorTwo, when);
                em.persist(inspection);
                em.flush();
                backdate("room_inspections", "created_at", inspection.getId(), when);
            }
        }

        // --- оборки -----------------------------------------------------------------------
        int[][] penalties = {{8, 4}, {17, 3}, {16, 5}, {24, 2}, {30, 6}};
        PenaltyReason[] reasons = {PenaltyReason.NOISE, PenaltyReason.DIRTY_ROOM, PenaltyReason.DIRTY_ROOM, PenaltyReason.CURFEW, PenaltyReason.BEHAVIOR};
        String[] penaltyNotes = {"музика след 22:00", "банята неизрядна 3 дни подред", "банята неизрядна", "върна се в 23:10", "груб тон към възпитател"};
        for (int i = 0; i < penalties.length; i++) {
            User s = students.get(penalties[i][0]);
            User counselor = s.getDormitory() == Dormitory.ONE ? counselorOne : counselorTwo;
            LocalDate given = today.minusDays(9 - i);
            DisciplinePenalty penalty = new DisciplinePenalty(s, penalties[i][1], reasons[i], penaltyNotes[i], counselor, null);
            em.persist(penalty);
            em.flush();
            backdate("discipline_penalties", "created_at", penalty.getId(), at(given, 19, 15));
            // Mornings already served (weekdays after the penalty, not today), leaving some to do.
            int served = 0;
            for (LocalDate day = given.plusDays(1); day.isBefore(today) && served < penalties[i][1] - 1; day = day.plusDays(1)) {
                if (day.getDayOfWeek() == DayOfWeek.SATURDAY || day.getDayOfWeek() == DayOfWeek.SUNDAY) {
                    continue;
                }
                boolean missed = i == 2 && served == 1;
                CleanupSession session = new CleanupSession(s, day, missed ? CleanupStatus.MISSED : CleanupStatus.DONE, counselor);
                em.persist(session);
                em.flush();
                backdate("cleanup_sessions", "created_at", session.getId(), at(day, 6, 55));
                if (missed) {
                    DisciplinePenalty extra = new DisciplinePenalty(s, 1, PenaltyReason.MISSED, "Не се яви на оборка", counselor, session.getId());
                    em.persist(extra);
                    em.flush();
                    backdate("discipline_penalties", "created_at", extra.getId(), at(day, 7, 30));
                } else {
                    served++;
                }
            }
        }

        // --- repairs ------------------------------------------------------------------------
        Object[][] repairs = {
                {0, "104Г", RepairCategory.DOOR, "Бравата на вратата заяжда", false, RepairStatus.FIXED, 12, 30},
                {3, "107М", RepairCategory.HEATING, "Радиаторът е студен", true, RepairStatus.FIXED, 10, 5},
                {9, "205Г", RepairCategory.PLUMBING, "Тече кранчето в банята", false, RepairStatus.FIXED, 8, 26},
                {14, "211М", RepairCategory.ELECTRICITY, "Не работи контактът до бюрото", false, RepairStatus.FIXED, 6, 20},
                {18, "214М", RepairCategory.FURNITURE, "Счупена вратичка на гардероба", false, RepairStatus.IN_PROGRESS, 4, 0},
                {21, "215Г", RepairCategory.INTERNET, "Слаб Wi-Fi в стаята", false, RepairStatus.NEW, 2, 0},
                {26, "308М", RepairCategory.DOOR, "Вратата на банята не се затваря", false, RepairStatus.NEW, 1, 0},
                {29, "311Г", RepairCategory.HEATING, "Не спира да тече вода от радиатора", true, RepairStatus.NEW, 0, 0},
        };
        for (Object[] r : repairs) {
            User s = students.get((Integer) r[0]);
            RepairRequest repair = new RepairRequest(s, (String) r[1], (RepairCategory) r[2], (String) r[3], ((RepairCategory) r[2]).isUrgent());
            Instant created = at(today.minusDays((Integer) r[6]), 17, 40);
            if (created.isAfter(now)) {
                created = now.minus(25, ChronoUnit.MINUTES);
            }
            if (r[5] != RepairStatus.NEW) {
                Instant handled = created.plus((Integer) r[7] == 0 ? 20 : (Integer) r[7], ChronoUnit.HOURS);
                if (handled.isAfter(now)) {
                    handled = now.minus(5, ChronoUnit.MINUTES);
                }
                repair.changeStatus((RepairStatus) r[5], r[5] == RepairStatus.FIXED ? "Готово." : "Чакаме резервна част.", maintenance, handled);
            }
            em.persist(repair);
            em.flush();
            backdate("repair_requests", "created_at", repair.getId(), created);
        }

        // --- kitchen ------------------------------------------------------------------------
        KitchenDevice[] devices = KitchenDevice.values();
        for (LocalDate day = first; day.isBefore(today); day = day.plusDays(1)) {
            int count = 2 + random.nextInt(5);
            for (int k = 0; k < count; k++) {
                User s = students.get(random.nextInt(34));
                Instant created = at(day, 15 + random.nextInt(7), random.nextInt(60));
                KitchenRequest request = new KitchenRequest(s, Set.of(devices[random.nextInt(devices.length)]), null);
                request.review(true, counselorOne, created.plus(5, ChronoUnit.MINUTES));
                request.finish(created.plus(70, ChronoUnit.MINUTES));
                em.persist(request);
                em.flush();
                backdate("kitchen_requests", "created_at", request.getId(), created);
            }
        }
        KitchenRequest cooking = new KitchenRequest(students.get(4), Set.of(KitchenDevice.STOVE_2, KitchenDevice.WASHER_1), "паста и едно пране");
        cooking.review(true, counselorOne, now.minus(20, ChronoUnit.MINUTES));
        em.persist(cooking);
        em.flush();
        backdate("kitchen_requests", "created_at", cooking.getId(), now.minus(25, ChronoUnit.MINUTES));
        KitchenRequest waitingOne = new KitchenRequest(students.get(11), Set.of(KitchenDevice.OVEN), "пица");
        em.persist(waitingOne);
        KitchenRequest waitingTwo = new KitchenRequest(students.get(19), Set.of(KitchenDevice.DRYER), null);
        em.persist(waitingTwo);

        // --- guests, sick today, noise, SOS ------------------------------------------------------
        visit(students.get(2), "Румяна Иванова", "майка", today.minusDays(6), "17:00", VisitStatus.LEFT, counselorOne, at(today.minusDays(6), 17, 5), at(today.minusDays(6), 18, 30));
        visit(students.get(15), "Петър Колев", "брат", today.minusDays(3), "16:30", VisitStatus.LEFT, counselorOne, at(today.minusDays(3), 16, 40), at(today.minusDays(3), 17, 50));
        visit(students.get(7), "Александра Тодорова", "приятелка", today, null, VisitStatus.INSIDE, counselorOne, now.minus(55, ChronoUnit.MINUTES), null);
        visit(students.get(20), "Стефан Маринов", "баща", today, "19:00", VisitStatus.APPROVED, counselorOne, null, null);
        visit(students.get(27), "Гергана Ангелова", "сестра", today.plusDays(1), "17:30", VisitStatus.PENDING, null, null, null);

        em.persist(new SickDay(students.get(10), today, "температура 38,2"));

        NoiseReport handled = new NoiseReport(students.get(23), Dormitory.ONE, "309", "силна музика");
        handled.handle(counselorOne, "Направена забележка.", at(today.minusDays(1), 22, 25));
        em.persist(handled);
        em.flush();
        backdate("noise_reports", "created_at", handled.getId(), at(today.minusDays(1), 22, 15));
        NoiseReport open = new NoiseReport(students.get(25), Dormitory.ONE, "316", "тропане и викане");
        em.persist(open);
        em.flush();
        backdate("noise_reports", "created_at", open.getId(), now.minus(15, ChronoUnit.MINUTES));

        sos(students.get(13), SosCategory.SICK, "Много ме боли коремът", counselorOne, at(today.minusDays(5), 21, 10), 160);
        sos(students.get(31), SosCategory.ROOM, "Спря токът в стаята", counselorOne, at(today.minusDays(2), 20, 5), 220);

        // --- evacuation drills -------------------------------------------------------------------
        drill(students, counselorOne, at(today.minusDays(12), 10, 0), 372, random);
        drill(students, counselorOne, at(today.minusDays(4), 10, 30), 286, random);

        // --- rules and announcements -------------------------------------------------------------
        DormRules rules = new DormRules(String.join("\n",
                "1. Вечерният час е 22:00. След него всички ученици са в стаите си.",
                "2. Стаите се поддържат чисти — проверката е всеки ден след училище.",
                "3. Външни лица се допускат само с одобрение от възпитателя и до 20:00.",
                "4. Кухнята и пералнята се ползват след заявка в системата.",
                "5. Тишина от 22:00 до 7:00.",
                "6. При нужда от помощ — бутонът SOS или директно при възпитателя. При опасност за живота — 112."), counselorOne);
        em.persist(rules);
        for (int i = 0; i < students.size(); i++) {
            if (i % 7 != 6) {
                em.persist(new RulesAcknowledgement(rules, students.get(i)));
            }
        }
        announcement("Спиране на водата", "Утре от 9:00 до 12:00 няма да има вода на 2-ри етаж заради ремонт на тръбите.", Dormitory.ONE, true, maintenance, now.minus(3, ChronoUnit.HOURS));
        announcement("Филмова вечер", "В петък от 19:30 в залата на 1-ви етаж. Носете си възглавници!", null, false, counselorOne, now.minus(1, ChronoUnit.DAYS));
        announcement("Нови правила за кухнята", "Всеки уред се заявява през системата. Микровълновата е до 10 минути.", Dormitory.ONE, false, counselorOne, now.minus(5, ChronoUnit.DAYS));

        em.flush();
    }

    // =====================================================================================
    // Helpers
    // =====================================================================================

    private User requireAdmin(Long userId) {
        if (!allowed) {
            throw new ForbiddenException("Демо режимът е изключен за тази инсталация.");
        }
        User user = userService.getCurrentUser(userId);
        if (user.getRole() != Role.ADMIN) {
            throw new ForbiddenException("Само администраторът управлява демо режима.");
        }
        return user;
    }

    private Instant at(LocalDate day, int hour, int minute) {
        return day.atStartOfDay(zone).toInstant().plus(hour, ChronoUnit.HOURS).plus(minute, ChronoUnit.MINUTES);
    }

    private void backdate(String table, String column, Long id, Instant when) {
        em.createNativeQuery("update " + table + " set " + column + " = :when where id = :id")
                .setParameter("when", when)
                .setParameter("id", id)
                .executeUpdate();
    }

    private User user(String name, String local, String hash, Role role, Dormitory dorm, String room) {
        User user = new User(name, local + DOMAIN, hash, role, dorm);
        user.setRoom(room);
        user.setEmailVerified(true);
        em.persist(user);
        return user;
    }

    private User student(int i, String room, Dormitory dorm, String hash) {
        boolean female = i % 2 == 1;
        int first = (i * 7) % MALE.length;
        int last = (i * 3 + i / 5) % SURNAMES.length;
        String name = (female ? FEMALE[first] : MALE[first]) + " " + SURNAMES[last] + (female ? "а" : "");
        String local = (female ? LATIN_FEMALE[first] : LATIN_MALE[first]) + "." + LATIN_SURNAMES[last] + (female ? "a" : "") + (i >= 20 ? String.valueOf(i) : "");
        return user(name, local, hash, Role.STUDENT, dorm, room);
    }

    private void visit(User student, String guest, String relation, LocalDate date, String time, VisitStatus status,
                       User counselor, Instant arrived, Instant left) {
        Visit visit = new Visit(student, guest, relation, date, time, null);
        Instant reviewed = arrived != null ? arrived.minus(3, ChronoUnit.HOURS) : clock.instant().minus(2, ChronoUnit.HOURS);
        if (status != VisitStatus.PENDING) {
            visit.moveTo(VisitStatus.APPROVED, counselor, reviewed);
        }
        if (status == VisitStatus.INSIDE || status == VisitStatus.LEFT) {
            visit.moveTo(VisitStatus.INSIDE, counselor, arrived);
        }
        if (status == VisitStatus.LEFT) {
            visit.moveTo(VisitStatus.LEFT, counselor, left);
        }
        em.persist(visit);
        em.flush();
        backdate("visits", "created_at", visit.getId(), reviewed.minus(1, ChronoUnit.HOURS));
    }

    private void sos(User student, SosCategory category, String message, User counselor, Instant created, int responseSeconds) {
        SosAlert alert = new SosAlert(student, category, message);
        alert.acknowledge(counselor, created.plusSeconds(responseSeconds));
        alert.resolve(counselor, "Всичко е наред.", created.plusSeconds(responseSeconds + 900));
        em.persist(alert);
        em.flush();
        backdate("sos_alerts", "created_at", alert.getId(), created);
    }

    private void drill(List<User> students, User counselor, Instant started, int seconds, Random random) {
        Evacuation evacuation = new Evacuation(Dormitory.ONE, true, counselor, started);
        evacuation.end(counselor, started.plusSeconds(seconds));
        em.persist(evacuation);
        for (User s : students) {
            if (s.getDormitory() != Dormitory.ONE) {
                continue;
            }
            EvacuationMark mark = new EvacuationMark(evacuation, s);
            mark.markOut(random.nextInt(4) == 0 ? s : counselor, started.plusSeconds(60 + random.nextInt(Math.max(1, seconds - 70))));
            em.persist(mark);
        }
    }

    private void announcement(String title, String body, Dormitory dorm, boolean important, User author, Instant when) {
        Announcement announcement = new Announcement(title, body, dorm, important, null, false, author);
        em.persist(announcement);
        em.flush();
        backdate("announcements", "created_at", announcement.getId(), when);
    }
}
