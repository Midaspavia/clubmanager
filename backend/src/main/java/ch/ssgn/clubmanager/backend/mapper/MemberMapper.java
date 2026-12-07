package ch.ssgn.clubmanager.backend.mapper;

import ch.ssgn.clubmanager.backend.csv.MemberCsvBean;
import ch.ssgn.clubmanager.backend.entity.Gender;
import ch.ssgn.clubmanager.backend.entity.Member;
import ch.ssgn.clubmanager.backend.entity.Role;
import ch.ssgn.clubmanager.backend.entity.UserAccount;
import ch.ssgn.clubmanager.backend.model.MemberDto;
import java.util.List;
import org.mapstruct.BeanMapping;
import org.mapstruct.InjectionStrategy;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;

/**
 * Mapper interface for mapping between Member entities and MemberDto DTOs.
 * This interface uses MapStruct to generate the implementation at compile time.
 * It provides methods to map a single Member entity to a MemberDto and vice versa,
 * as well as methods to map lists of these types.
 */
@Mapper(
        componentModel = "spring",
        uses = {GroupMapper.class},
        injectionStrategy = InjectionStrategy.CONSTRUCTOR)
public interface MemberMapper {
    /**
     * Maps a Member entity to a MemberDto. The guardian field is mapped to the guardian's ID.
     *
     * @param member The Member entity to be mapped.
     * @return The corresponding MemberDto.
     */
    @Mapping(target = "guardian", source = "guardian.id")
    @Mapping(target = "ahv", source = "AHV")
    @Mapping(target = "address.street", source = "street")
    @Mapping(target = "address.city", source = "city")
    @Mapping(target = "address.postcode", source = "postcode")
    @Mapping(target = "address.country", source = "country")
    @Mapping(target = "groups", source = "groupMemberships")
    MemberDto toMemberDto(Member member);

    /**
     * Maps a MemberDto to a Member entity.
     * The guardian field is ignored during mapping.
     * The groupMemberships field is ignored during mapping, needs to be set manually.
     *
     * @param memberDto The MemberDto to be mapped.
     * @return The corresponding Member entity.
     */
    @Mapping(target = "guardian", ignore = true)
    @Mapping(target = "groupMemberships", ignore = true)
    @Mapping(target = "eventEntries", ignore = true)
    @Mapping(target = "AHV", source = "ahv")
    @Mapping(target = "street", source = "address.street")
    @Mapping(target = "city", source = "address.city")
    @Mapping(target = "postcode", source = "address.postcode")
    @Mapping(target = "country", source = "address.country")
    Member toMember(MemberDto memberDto);

    /**
     * Update target members attributes with the values from the source.
     * Null values do not overwrite target attributes.
     *
     * @param source MemberDto containing new data
     * @param target The member to update
     */
    @Mapping(target = "guardian", ignore = true)
    @Mapping(target = "groupMemberships", ignore = true)
    @Mapping(target = "eventEntries", ignore = true)
    @Mapping(target = "AHV", source = "ahv")
    @Mapping(target = "street", source = "address.street")
    @Mapping(target = "city", source = "address.city")
    @Mapping(target = "postcode", source = "address.postcode")
    @Mapping(target = "country", source = "address.country")
    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    void updateMemberFromDto(MemberDto source, @MappingTarget Member target);

    /**
     * Maps a list of Member entities to a list of MemberDtos.
     *
     * @param members The list of Member entities to be mapped.
     * @return The corresponding list of MemberDtos.
     */
    List<MemberDto> toMemberDtos(List<Member> members);

    /**
     * Maps a list of MemberDtos to a list of Member entities. The guardian field is ignored during mapping.
     *
     * @param memberDtos The list of MemberDtos to be mapped.
     * @return The corresponding list of Member entities.
     */
    List<Member> toMembers(List<MemberDto> memberDtos);

    /**
     * Maps a Gender to a GenderEnum.
     * @param gender Gender
     * @return GenderEnum
     */
    MemberDto.GenderEnum toGenderEnum(Gender gender);

    /**
     * Maps a MemberCsvBean (parsed from CSV) to a MemberDto.
     * Uses expressions to parse dates and map gender enum.
     */
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "guardian", ignore = true)
    @Mapping(target = "groups", ignore = true)
    @Mapping(target = "role", ignore = true)
    @Mapping(target = "firstName", source = "firstName")
    @Mapping(target = "lastName", source = "lastName")
    @Mapping(target = "ahv", source = "ahv")
    @Mapping(
            target = "birthDate",
            expression = "java(bean.getBirthDate() != null && !bean.getBirthDate().isEmpty() ? "
                    + "java.time.LocalDate.parse(bean.getBirthDate()) : null)")
    @Mapping(target = "email", source = "email")
    @Mapping(target = "phone", source = "phone")
    @Mapping(
            target = "joinDate",
            expression = "java(bean.getJoinDate() != null && !bean.getJoinDate().isEmpty() ? "
                    + "java.time.LocalDate.parse(bean.getJoinDate()) : null)")
    @Mapping(
            target = "gender",
            expression = "java(bean.getGender() != null && !bean.getGender().isEmpty() ? "
                    + "ch.ssgn.clubmanager.backend.model.MemberDto.GenderEnum."
                    + "fromValue(bean.getGender().toLowerCase()) : null)")
    @Mapping(target = "address.street", source = "strasse")
    @Mapping(target = "address.city", source = "stadt")
    @Mapping(target = "address.postcode", source = "postleitzahl")
    @Mapping(target = "address.country", source = "land")
    @Mapping(target = "nationality", source = "nationalitaet")
    @Mapping(target = "comment", source = "kommentar")
    MemberDto mapCsvBeanToMemberDto(MemberCsvBean bean);

    /**
     * convert a MemberDto to a CSV row (String array)
     * @param m the MemberDto to convert
     * @return a String array representing the CSV row, with empty strings for null values
     */
    default String[] toCsvRow(MemberDto m, UserAccount userAccount) {
        String street = "";
        String country = "";
        String city = "";
        String postcode = "";
        if (m.getAddress() != null) {
            street = DtoParser.parseField(m.getAddress().getStreet());
            country = DtoParser.parseField(m.getAddress().getCountry());
            city = DtoParser.parseField(m.getAddress().getCity());
            postcode = DtoParser.parseField(m.getAddress().getPostcode());
        }

        if (userAccount != null && userAccount.getRole() == Role.TRAINER) {
            return new String[] {
                DtoParser.parseField(m.getFirstName()),
                DtoParser.parseField(m.getLastName()),
                DtoParser.parseField(m.getBirthDate()),
                DtoParser.parseField(m.getEmail()),
                DtoParser.parseField(m.getPhone()),
                DtoParser.parseField(m.getGender()),
            };
        }

        return new String[] {
            DtoParser.parseField(m.getFirstName()),
            DtoParser.parseField(m.getLastName()),
            DtoParser.parseField(m.getAhv()),
            DtoParser.parseField(m.getLicenseNumber()),
            DtoParser.parseField(m.getBirthDate()),
            DtoParser.parseField(m.getEmail()),
            DtoParser.parseField(m.getPhone()),
            street,
            country,
            city,
            postcode,
            DtoParser.parseField(m.getJoinDate()),
            DtoParser.parseField(m.getGender()),
            DtoParser.parseField(m.getNationality()),
            DtoParser.parseField(m.getComment())
        };
    }

    final class DtoParser {
        private DtoParser() {}

        static String parseField(Object str) {
            return str == null ? "" : str.toString();
        }
    }
}
