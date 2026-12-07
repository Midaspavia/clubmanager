export type EventResponse = "accepted" | "declined";

export type EventFormData = {
    name: string;
    description: string;
    type: string;
    date: string;
    startTime: string;
    endTime: string;
    assemblyTime: string;
    location: {
        name: string;
        street: string;
        city: string;
        postcode: string;
        country: string;
    };
    registrationDeadline: string;
    invitedGroupIds: string[];
    invitedMemberIds: string[];
    organiserId: string;
    material: string;
    misc: string;
};
