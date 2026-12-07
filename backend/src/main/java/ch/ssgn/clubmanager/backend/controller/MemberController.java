package ch.ssgn.clubmanager.backend.controller;

import ch.ssgn.clubmanager.backend.api.MemberApi;
import ch.ssgn.clubmanager.backend.entity.Member;
import ch.ssgn.clubmanager.backend.entity.UserAccount;
import ch.ssgn.clubmanager.backend.exception.ApiException;
import ch.ssgn.clubmanager.backend.exception.ErrorCode;
import ch.ssgn.clubmanager.backend.model.ImportResultDto;
import ch.ssgn.clubmanager.backend.model.MemberDto;
import ch.ssgn.clubmanager.backend.model.MemberPageDto;
import ch.ssgn.clubmanager.backend.model.SearchRequestDto;
import ch.ssgn.clubmanager.backend.model.UpdateMemberRoleRequestDto;
import ch.ssgn.clubmanager.backend.repository.MemberRepository;
import ch.ssgn.clubmanager.backend.security.AuthenticatedUserProvider;
import ch.ssgn.clubmanager.backend.service.MemberService;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * Controller for handling member-related API requests.
 * This class implements the MembersApi interface generated from the OpenAPI specification.
 */
@RestController
public class MemberController implements MemberApi {

    private static final Logger LOGGER = LoggerFactory.getLogger(MemberController.class);

    private final MemberService memberService;
    private final MemberRepository memberRepository;
    private final AuthenticatedUserProvider authenticatedUserProvider;

    public MemberController(
            MemberService memberService,
            MemberRepository memberRepository,
            AuthenticatedUserProvider authenticatedUserProvider) {
        this.memberService = memberService;
        this.memberRepository = memberRepository;
        this.authenticatedUserProvider = authenticatedUserProvider;
    }

    /**
     * Creates a new member.
     *
     * @param memberDto The member data transfer object containing the details of the member to be created.
     * @return A ResponseEntity containing the created MemberDto and an appropriate HTTP status code.
     */
    @Override
    @PreAuthorize("hasAnyRole('ADMIN')")
    public ResponseEntity<MemberDto> createMember(MemberDto memberDto) {
        LOGGER.info("POST /members called");
        UserAccount userAccount = authenticatedUserProvider.getCurrentUserAccount();
        Member member = memberRepository
                .findByUserAccount(userAccount)
                .orElseThrow(() -> new ApiException(ErrorCode.MEMBER_NOT_FOUND));
        MemberDto createdMember = memberService.create(memberDto, member);
        return new ResponseEntity<>(createdMember, HttpStatus.CREATED);
    }

    /**
     * Retrieves a member by its ID.
     *
     * @param id The UUID of the member to retrieve.
     * @return A ResponseEntity containing the found MemberDto and an appropriate HTTP status code.
     */
    @Override
    @PreAuthorize("hasAnyRole('ADMIN')")
    public ResponseEntity<MemberDto> getMember(UUID id) {
        LOGGER.info("GET /members/{} called", id);

        MemberDto memberDto = memberService.findById(id);
        return new ResponseEntity<>(memberDto, HttpStatus.OK);
    }

    /**
     * Lists members with pagination.
     *
     * @param page The page number to retrieve (1-based).
     * @param size The number of members per page.
     * @return A ResponseEntity containing a MemberPageDto with the members for the requested page and pagination
     * information, along with an appropriate HTTP status code.
     */
    @Override
    @PreAuthorize("hasAnyRole('ADMIN','TRAINER')")
    public ResponseEntity<MemberPageDto> listMembers(Integer page, Integer size) {
        LOGGER.info("GET /members called with page={} size={}", page, size);
        UserAccount userAccount = authenticatedUserProvider.getCurrentUserAccount();
        Page<MemberDto> memberPage = memberService.findAllWithPagination(page, size, userAccount);

        MemberPageDto memberPageDto = new MemberPageDto();
        memberPageDto.setContent(memberPage.getContent());
        memberPageDto.setPageNumber(memberPage.getNumber());
        memberPageDto.setPageSize(memberPage.getSize());
        memberPageDto.setTotalElements((int) memberPage.getTotalElements());
        memberPageDto.setTotalPages(memberPage.getTotalPages());

        return new ResponseEntity<>(memberPageDto, HttpStatus.OK);
    }

    /**
     * Deletes a member by its ID.
     *
     * @param id The UUID of the member to delete.
     * @return A ResponseEntity with an appropriate HTTP status code indicating the result of the delete operation.
     */
    @Override
    @PreAuthorize("hasAnyRole('ADMIN')")
    public ResponseEntity<Void> deleteMember(UUID id) {
        LOGGER.info("DELETE /members/{id} called with id={}", id);
        memberService.deleteById(id);
        LOGGER.info("Member deleted with id={}", id);
        return new ResponseEntity<>(HttpStatus.NO_CONTENT);
    }

    /**
     * Updates the attributes of a member.
     *
     * @param id        UUID of the member
     * @param memberDto MemberDto containing the new information
     * @return HTTP Code based on API specification
     */
    @Override
    @PreAuthorize("hasAnyRole('ADMIN')")
    public ResponseEntity<MemberDto> updateMember(UUID id, MemberDto memberDto) {
        LOGGER.info("PATCH /members/{} called", id);
        MemberDto updated = memberService.updateMember(id, memberDto);
        return new ResponseEntity<>(updated, HttpStatus.OK);
    }

    /**
     * Searches for members which match the supplied search string and group, with pagination.
     *
     * @param searchRequestDto search request
     * @return List of matching members, empty if none are found
     */
    @Override
    @PreAuthorize("hasAnyRole('ADMIN', 'TRAINER')")
    public ResponseEntity<MemberPageDto> searchMembers(SearchRequestDto searchRequestDto) {
        LOGGER.info(
                "GET /members/search called with search={} groups={} page={} size={}",
                searchRequestDto.getSearchString(),
                searchRequestDto.getGroups(),
                searchRequestDto.getPage(),
                searchRequestDto.getSize());
        UserAccount userAccount = authenticatedUserProvider.getCurrentUserAccount();
        MemberPageDto memberPageDto = memberService.searchMembers(searchRequestDto, userAccount);
        return new ResponseEntity<>(memberPageDto, HttpStatus.OK);
    }

    /**
     * Imports members from a CSV file.
     *
     * @param file  CSV file containing member data
     * @param separator  (optional) The separator used in the CSV file (default is comma)
     * @return An ImportResultDto containing the results of the import operation,
     * including the number of processed, created, and updated records,
     * as well as any errors encountered during the import.
     */
    @Override
    @PreAuthorize("hasAnyRole('ADMIN')")
    public ResponseEntity<ImportResultDto> importMembersCsv(MultipartFile file, String separator) {
        LOGGER.info("POST /members/import called with separator={}", separator);
        UserAccount userAccount = authenticatedUserProvider.getCurrentUserAccount();
        Member member = memberRepository
                .findByUserAccount(userAccount)
                .orElseThrow(() -> new ApiException(ErrorCode.MEMBER_NOT_FOUND));
        ImportResultDto result = memberService.importMembersFromCsv(file, separator, member);
        return new ResponseEntity<>(result, HttpStatus.OK);
    }

    /**
     * Exports members to a CSV file based on the search criteria.
     *
     * @param searchRequestDto (optional) The search criteria for filtering members to export.
     * @return A ResponseEntity containing the CSV file as a Resource and appropriate HTTP headers for download.
     */
    @Override
    @PreAuthorize("hasAnyRole('ADMIN', 'TRAINER')")
    public ResponseEntity<Resource> exportMembersCsv(SearchRequestDto searchRequestDto) {
        LOGGER.info("POST /members/export called");
        UserAccount userAccount = authenticatedUserProvider.getCurrentUserAccount();
        Resource csvResource = memberService.exportMembersToCsv(searchRequestDto, userAccount);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType("text/csv; charset=UTF-8"));
        headers.setContentDispositionFormData("attachment", "members.csv");
        return new ResponseEntity<>(csvResource, headers, HttpStatus.OK);
    }

    /**
     * Updates the role of a member.
     * @param id The id of the member
     * @param dto The role to update
     * @return HTTP Code based on API specification
     */
    @Override
    @PreAuthorize("hasAnyRole('ADMIN')")
    public ResponseEntity<Void> updateMemberRole(UUID id, UpdateMemberRoleRequestDto dto) {
        LOGGER.info("PUT /members/{}/role called with role={}", id, dto.getRole());
        memberService.updateRole(id, dto.getRole());
        return ResponseEntity.noContent().build();
    }
}
