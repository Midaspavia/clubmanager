import type { GroupMember } from "@/api/model/groupMember"
import type { Member } from "@/api/model/member"

/**
 * Extracts a unique identifier for a member-like object, prioritizing 'id' and falling back to 'memberId'.
 * There are two main member-like types in the application: 'Member' (with 'id') and 'GroupMember' (with 'memberId').
 */
export function getMemberId(member: Member | GroupMember): string {
    if ("id" in member && member.id) {
        return member.id
    }

    if ("memberId" in member && member.memberId) {
        return member.memberId
    }

    return ""
}