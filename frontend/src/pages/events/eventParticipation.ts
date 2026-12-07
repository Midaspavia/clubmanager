import type { ParticipationStatus } from "@/api/model";

type RefetchFn = () => Promise<unknown> | void;

type UpdateEventParticipationArgs = {
    eventId: string;
    memberId: string;
    status: ParticipationStatus;
    setEventParticipationAsync: (args: {
        id: string;
        memberId: string;
        data: { status: ParticipationStatus };
    }) => Promise<unknown>;
    refetches?: Array<RefetchFn | undefined>;
};

export async function updateEventParticipation({
    eventId,
    memberId,
    status,
    setEventParticipationAsync,
    refetches,
}: UpdateEventParticipationArgs): Promise<void> {
    await setEventParticipationAsync({
        memberId,
        id: eventId,
        data: { status },
    });

    if (!refetches?.length) {
        return;
    }

    await Promise.all(refetches.map((refetch) => Promise.resolve(refetch?.())));
}