import type { ParticipationStatus } from "@/api/model";
import { isDateInPast } from "@/utils/date_time";
import dayjs from "dayjs";

type ParticipationDisabledArgs = {
    registrationDeadline?: string;
    isRegistrationClosed?: boolean;
    participationStatus?: ParticipationStatus | null;
};

type ParticipationState = {
    isRegistrationClosed: boolean;
    isParticipationDisabled: boolean;
};

export function getParticipationState({
    registrationDeadline,
    isRegistrationClosed,
    participationStatus,
}: ParticipationDisabledArgs): ParticipationState {
    const registrationClosed = typeof isRegistrationClosed === "boolean"
        ? isRegistrationClosed
        : registrationDeadline
            ? isDateInPast(dayjs(registrationDeadline))
            : false;
    const isInvited = participationStatus !== undefined && participationStatus !== null;
    return {
        isRegistrationClosed: registrationClosed,
        isParticipationDisabled: registrationClosed || !isInvited,
    };
}
