Table members {
id uuid [primary key]
firstname varchar(100)
lastname varchar(100)
birthdate date
email varchar(100)
street varchar(100)
housenumber varchar(10)
place varchar(100)
postcode varchar(10)
phonenumber varchar(15)
guardian uuid
joindate date
ahv varchar(16)
gender id

checks {
`email = valid` [name: 'email_validation']
`date < today` [name: 'date_validation']
`phonenumber = valid` [name: 'phone_validation']
`joindate > birthdate` [name: 'joindate_validation']
`ahv = valid` [name: 'ahv_valid']
}
}
Ref member_guardian: members.guardian < members.id
Ref member_gender: members.gender < genders.id
Ref member_authentication: members.id <> authentication.id

Table authentication {
id int [primary key]
password varchar(32)
role id
}
Ref authentication_role: authentication.role < roles.id

Table roles {
id int [primary key]
name varchar(25)
}

Table genders {
id integer [primary key]
gender varchar(25)
}

Table groups {
id uuid [primary key]
name varchar(100)
description varchar(255)
parent uuid
}
Ref group_group: groups.parent < groups.id

Table groups_members {
member uuid [primary key]
group uuid [primary key]
isgroupleader boolean
}
Ref groups_members_member: groups_members.member < members.id
Ref groups_members_group: groups_members.group < groups.id

Table emails {
id uuid [primary key]
status id
sender id
receiver id
subject varchar(100)
content text
attachment bytea
}
Ref emails_emailstatus: emails.status < email_status.id
Ref emails_sender: emails.sender < members.id
Ref emails_sender: emails.receiver < members.id

Table email_status {
id int [primary key]
name varchar(10)
}

Table logentries {
id uuid [primary key]
user id
level varchar(25)
changedobject varchar(100)
change varchar(255)
}
Ref logentries_user: logentries.user < members.id

Table events {
id uuid [primary key]
type id
name varchar(100)
description text
place varchar(100)
start datetime
end datetime
invitedgroup id
visibletogroup id
}
Ref events_invitedgroup_groups: events.invitedgroup < groups.id
Ref events_visibletogroup_groups: events.visibletogroup < groups.id
Ref events_eventtype: events.type < eventtypes.id

Table eventtypes {
id int [primary key]
name varchar(100)
}

Table evententries {
member id
event id
status id
}
Ref evententries_member: evententries.member < members.id
Ref evententries_event: evententries.event < events.id
Ref evententries_status: evententries.status < evententrystatuses.id

Table evententrystatuses {
id int [primary key]
name varchar(100)
}

Table fees {
id uuid [primary key]
name varchar(100)
amount float
}

Table memberfees {
id uuid [primary key]
member id
fee id
value date
paid date
}
Ref memberfees_member: members.id < memberfees.member
Ref memberfees_fee: fees.id < memberfees.fee