package ch.ssgn.clubmanager.backend.repository;

import ch.ssgn.clubmanager.backend.entity.EmailAttachment;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EmailAttachmentRepository extends JpaRepository<EmailAttachment, UUID> {}
