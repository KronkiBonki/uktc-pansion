package bg.uktc.pansion.repository;

import bg.uktc.pansion.domain.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCaseAndIdNot(String email, Long id);

    List<User> findAllByOrderByCreatedAtDesc();

    /** Students of a given dormitory (or all students when {@code dormitory} is null), by name. */
    @Query("""
            select u from User u
            where u.role = bg.uktc.pansion.domain.enums.Role.STUDENT
              and (:dormitory is null or u.dormitory = :dormitory)
            order by u.fullName asc
            """)
    List<User> findStudentsByDormitory(@Param("dormitory") bg.uktc.pansion.domain.enums.Dormitory dormitory);

    /**
     * Emails that should be notified about events in a given dormitory: all admins plus the
     * counselors on duty there today - those set to that dormitory or to both (dormitory null).
     * With {@code dormitory} null, all counselors.
     */
    @Query("""
            select distinct u.email from User u
            where u.role = bg.uktc.pansion.domain.enums.Role.ADMIN
               or (u.role = bg.uktc.pansion.domain.enums.Role.COUNSELOR
                   and (:dormitory is null or u.dormitory is null or u.dormitory = :dormitory))
            """)
    List<String> findStaffEmailsForDormitory(@Param("dormitory") bg.uktc.pansion.domain.enums.Dormitory dormitory);

    @Query("""
            select u.email from User u
            where u.role = bg.uktc.pansion.domain.enums.Role.MAINTENANCE
            """)
    List<String> findMaintenanceEmails();

    @Query("""
            select u.email from User u
            where u.role = bg.uktc.pansion.domain.enums.Role.ADMIN
            """)
    List<String> findAdminEmails();

    /** Everyone an announcement reaches: users of that dorm plus users without a dorm (admins, maintenance). */
    @Query("""
            select u.email from User u
            where :dormitory is null or u.dormitory is null or u.dormitory = :dormitory
            """)
    List<String> findEmailsForAudience(@Param("dormitory") bg.uktc.pansion.domain.enums.Dormitory dormitory);
}
