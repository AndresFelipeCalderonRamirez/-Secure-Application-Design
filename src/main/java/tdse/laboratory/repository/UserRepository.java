package tdse.laboratory.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tdse.laboratory.model.User;

import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByUsername(String username);
}
