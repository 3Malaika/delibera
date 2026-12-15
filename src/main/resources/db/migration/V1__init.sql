-- Delibera configuration module - PostgreSQL baseline (issue #10).
-- Generated from the JPA model with the PostgreSQL dialect, then reviewed.
-- The audit journal is append-only: application role grants and a trigger
-- both refuse UPDATE and DELETE (issues #6 and #10).

create extension if not exists "pgcrypto";

    create table academic_level (
        id uuid not null,
        created_at timestamp(6) with time zone not null,
        updated_at timestamp(6) with time zone not null,
        version bigint not null,
        active boolean not null,
        code varchar(255) not null,
        label varchar(255) not null,
        order_index integer not null,
        programme_id uuid not null,
        primary key (id),
        constraint uk_level_programme_code unique (programme_id, code)
    );

    create table academic_year (
        id uuid not null,
        created_at timestamp(6) with time zone not null,
        updated_at timestamp(6) with time zone not null,
        version bigint not null,
        ends_on date not null,
        label varchar(255) not null unique,
        starts_on date not null,
        status varchar(24) not null check (status in ('OPEN','CLOSED','ARCHIVED')),
        primary key (id)
    );

    create table app_user (
        id uuid not null,
        created_at timestamp(6) with time zone not null,
        updated_at timestamp(6) with time zone not null,
        version bigint not null,
        display_name varchar(255) not null,
        email varchar(255) not null unique,
        last_login_at timestamp(6) with time zone,
        mfa_enabled boolean not null,
        password_hash varchar(255),
        sso_subject varchar(255) unique,
        status varchar(24) not null check (status in ('ACTIVE','SUSPENDED')),
        primary key (id)
    );

    create table assignment (
        id uuid not null,
        created_at timestamp(6) with time zone not null,
        updated_at timestamp(6) with time zone not null,
        version bigint not null,
        active boolean not null,
        motif text,
        session_id uuid,
        valid_from timestamp(6) with time zone not null,
        valid_to timestamp(6) with time zone,
        establishment_id uuid,
        role_id uuid not null,
        user_id uuid not null,
        primary key (id)
    );

    create table audit_event (
        id uuid not null,
        created_at timestamp(6) with time zone not null,
        updated_at timestamp(6) with time zone not null,
        version bigint not null,
        action varchar(255) not null,
        actor_email varchar(255) not null,
        actor_id uuid,
        actor_role varchar(255) not null,
        after_json text,
        before_json text,
        correlation_id varchar(255),
        device varchar(512),
        establishment_code varchar(255),
        hash varchar(64) not null,
        ip varchar(128),
        motif text,
        object_id varchar(255) not null,
        object_type varchar(255) not null,
        prev_hash varchar(64),
        session_id uuid,
        user_agent varchar(512),
        primary key (id)
    );

    create table class_group (
        id uuid not null,
        created_at timestamp(6) with time zone not null,
        updated_at timestamp(6) with time zone not null,
        version bigint not null,
        active boolean not null,
        code varchar(255) not null,
        label varchar(255) not null,
        academic_year_id uuid not null,
        level_id uuid not null,
        primary key (id),
        constraint uk_class_level_year_code unique (level_id, academic_year_id, code)
    );

    create table cycle (
        id uuid not null,
        created_at timestamp(6) with time zone not null,
        updated_at timestamp(6) with time zone not null,
        version bigint not null,
        active boolean not null,
        code varchar(255) not null,
        label varchar(255) not null,
        establishment_id uuid not null,
        primary key (id),
        constraint uk_cycle_establishment_code unique (establishment_id, code)
    );

    create table deliberation_result (
        id uuid not null,
        created_at timestamp(6) with time zone not null,
        updated_at timestamp(6) with time zone not null,
        version bigint not null,
        annual_credits numeric(10,2),
        applied_rule_id uuid,
        applied_rule_key varchar(255),
        applied_rule_version integer,
        average numeric(8,3),
        computed_at timestamp(6) with time zone not null,
        cumulative_credits numeric(10,2),
        debts_json text,
        decided_at timestamp(6) with time zone,
        decided_by uuid,
        decision varchar(64),
        explanation_json text,
        motif text,
        proposed_decision varchar(64),
        session_id uuid not null,
        student_id uuid not null,
        primary key (id),
        constraint uk_result_session_student unique (session_id, student_id)
    );

    create table deliberation_session (
        id uuid not null,
        created_at timestamp(6) with time zone not null,
        updated_at timestamp(6) with time zone not null,
        version bigint not null,
        closed_at timestamp(6) with time zone,
        code varchar(255) not null unique,
        created_by uuid,
        data_hash varchar(64),
        opened_at timestamp(6) with time zone,
        rules_snapshot text,
        status varchar(24) not null check (status in ('DRAFT','OPEN','SUSPENDED','CLOSED','ARCHIVED')),
        academic_year_id uuid not null,
        establishment_id uuid not null,
        primary key (id)
    );

    create table document (
        id uuid not null,
        created_at timestamp(6) with time zone not null,
        updated_at timestamp(6) with time zone not null,
        version bigint not null,
        doc_version integer not null,
        file_name varchar(255) not null,
        generated_at timestamp(6) with time zone not null,
        hash varchar(64) not null,
        published_at timestamp(6) with time zone,
        signatures_json text,
        type varchar(32) not null,
        withdrawn_at timestamp(6) with time zone,
        session_id uuid not null,
        primary key (id)
    );

    create table ec (
        id uuid not null,
        created_at timestamp(6) with time zone not null,
        updated_at timestamp(6) with time zone not null,
        version bigint not null,
        active boolean not null,
        code varchar(255) not null,
        credits numeric(8,2) not null,
        label varchar(255) not null,
        ue_id uuid not null,
        primary key (id),
        constraint uk_ec_ue_code unique (ue_id, code)
    );

    create table enrollment (
        id uuid not null,
        created_at timestamp(6) with time zone not null,
        updated_at timestamp(6) with time zone not null,
        version bigint not null,
        level integer not null,
        status varchar(24) not null,
        academic_year_id uuid not null,
        programme_id uuid not null,
        student_id uuid not null,
        primary key (id),
        constraint uk_enrollment_student_year unique (student_id, academic_year_id)
    );

    create table establishment (
        id uuid not null,
        created_at timestamp(6) with time zone not null,
        updated_at timestamp(6) with time zone not null,
        version bigint not null,
        accent_color varchar(255) not null,
        active boolean not null,
        code varchar(255) not null unique,
        name varchar(255) not null,
        primary key (id)
    );

    create table evaluation (
        id uuid not null,
        created_at timestamp(6) with time zone not null,
        updated_at timestamp(6) with time zone not null,
        version bigint not null,
        active boolean not null,
        code varchar(255) not null,
        label varchar(255) not null,
        max_score numeric(8,2) not null,
        weight numeric(8,2) not null,
        type_id uuid not null,
        ue_id uuid not null,
        primary key (id),
        constraint uk_evaluation_ue_code unique (ue_id, code)
    );

    create table evaluation_type (
        id uuid not null,
        created_at timestamp(6) with time zone not null,
        updated_at timestamp(6) with time zone not null,
        version bigint not null,
        active boolean not null,
        code varchar(16) not null unique,
        default_weight numeric(8,2),
        label varchar(255) not null,
        primary key (id)
    );

    create table grade (
        id uuid not null,
        created_at timestamp(6) with time zone not null,
        updated_at timestamp(6) with time zone not null,
        version bigint not null,
        attempt integer not null,
        note text,
        recorded_at timestamp(6) with time zone not null,
        recorded_by uuid,
        session_code varchar(16) not null,
        source varchar(24) not null,
        status varchar(24) not null check (status in ('ACTIVE','SUPERSEDED','REJECTED')),
        superseded_by_id uuid,
        grade_value numeric(8,2) not null,
        enrollment_id uuid,
        evaluation_id uuid not null,
        student_id uuid not null,
        primary key (id),
        constraint uk_grade_evaluation_student_attempt unique (evaluation_id, student_id, attempt)
    );

    create table import_batch (
        id uuid not null,
        created_at timestamp(6) with time zone not null,
        updated_at timestamp(6) with time zone not null,
        version bigint not null,
        committed_at timestamp(6) with time zone,
        committed_by uuid,
        created_by uuid,
        dataset varchar(48) not null check (dataset in ('REFERENTIAL_UE','REFERENTIAL_ASSIGNMENT')),
        file_name varchar(255) not null,
        frozen boolean not null,
        headers_json text,
        mapping_auto boolean not null,
        mapping_json text,
        mime_type varchar(255),
        note text,
        rows_created integer not null,
        rows_error integer not null,
        rows_total integer not null,
        rows_updated integer not null,
        rows_valid integer not null,
        rows_warning integer not null,
        session_label varchar(24),
        sha256 varchar(64) not null,
        size_bytes bigint not null,
        status varchar(24) not null check (status in ('UPLOADED','VALIDATED','COMMITTED','FAILED')),
        summary_json text,
        validated_at timestamp(6) with time zone,
        academic_year_id uuid,
        establishment_id uuid not null,
        primary key (id)
    );

    create table import_row (
        id uuid not null,
        created_at timestamp(6) with time zone not null,
        updated_at timestamp(6) with time zone not null,
        version bigint not null,
        data_json text,
        entity_key varchar(255),
        label varchar(255),
        line_number integer not null,
        messages_json text,
        parent_key varchar(255),
        raw_json text,
        status varchar(16) not null check (status in ('VALID','WARNING','ERROR')),
        batch_id uuid not null,
        primary key (id),
        constraint uk_import_row_batch_line unique (batch_id, line_number)
    );

    create table permission (
        id uuid not null,
        created_at timestamp(6) with time zone not null,
        updated_at timestamp(6) with time zone not null,
        version bigint not null,
        category varchar(255) not null,
        code varchar(255) not null unique,
        description text,
        label varchar(255) not null,
        primary key (id)
    );

    create table programme (
        id uuid not null,
        created_at timestamp(6) with time zone not null,
        updated_at timestamp(6) with time zone not null,
        version bigint not null,
        active boolean not null,
        code varchar(255) not null,
        label varchar(255) not null,
        cycle_id uuid not null,
        primary key (id),
        constraint uk_programme_cycle_code unique (cycle_id, code)
    );

    create table role (
        id uuid not null,
        created_at timestamp(6) with time zone not null,
        updated_at timestamp(6) with time zone not null,
        version bigint not null,
        code varchar(255) not null unique,
        description text,
        label varchar(255) not null,
        system_role boolean not null,
        primary key (id)
    );

    create table role_permission (
        role_id uuid not null,
        permission_id uuid not null,
        primary key (role_id, permission_id)
    );

    create table rule_condition (
        id uuid not null,
        created_at timestamp(6) with time zone not null,
        updated_at timestamp(6) with time zone not null,
        version bigint not null,
        group_code varchar(32) not null,
        kind varchar(48) not null,
        label varchar(255),
        operator varchar(16) not null,
        sort_order integer not null,
        target_level integer,
        ue_code varchar(255),
        threshold_value numeric(12,4),
        rule_version_id uuid not null,
        primary key (id)
    );

    create table rule_definition (
        id uuid not null,
        created_at timestamp(6) with time zone not null,
        updated_at timestamp(6) with time zone not null,
        version bigint not null,
        academic_year_label varchar(255) not null,
        created_by uuid,
        cycle_code varchar(255),
        from_level integer not null,
        rule_key varchar(255) not null unique,
        label varchar(255) not null,
        programme_code varchar(255),
        speciality_code varchar(255),
        to_level integer not null,
        establishment_id uuid not null,
        primary key (id)
    );

    create table rule_version (
        id uuid not null,
        created_at timestamp(6) with time zone not null,
        updated_at timestamp(6) with time zone not null,
        version bigint not null,
        activated_at timestamp(6) with time zone,
        approved_at timestamp(6) with time zone,
        approved_by uuid,
        created_by uuid,
        effective_from date,
        effective_to date,
        frozen boolean not null,
        justification text,
        simulation boolean not null,
        status varchar(24) not null check (status in ('DRAFT','SUBMITTED','APPROVED','REJECTED','ACTIVE','ARCHIVED')),
        submitted_at timestamp(6) with time zone,
        version_number integer not null,
        rule_id uuid not null,
        primary key (id),
        constraint uk_rule_version_number unique (rule_id, version_number)
    );

    create table semester (
        id uuid not null,
        created_at timestamp(6) with time zone not null,
        updated_at timestamp(6) with time zone not null,
        version bigint not null,
        code varchar(255) not null unique,
        label varchar(255) not null,
        order_index integer not null,
        primary key (id)
    );

    create table speciality (
        id uuid not null,
        created_at timestamp(6) with time zone not null,
        updated_at timestamp(6) with time zone not null,
        version bigint not null,
        active boolean not null,
        code varchar(255) not null,
        label varchar(255) not null,
        programme_id uuid not null,
        primary key (id),
        constraint uk_speciality_programme_code unique (programme_id, code)
    );

    create table student (
        id uuid not null,
        created_at timestamp(6) with time zone not null,
        updated_at timestamp(6) with time zone not null,
        version bigint not null,
        active boolean not null,
        first_name varchar(255) not null,
        last_name varchar(255) not null,
        level integer not null,
        matricule varchar(255) not null,
        establishment_id uuid not null,
        programme_id uuid,
        primary key (id),
        constraint uk_student_establishment_matricule unique (establishment_id, matricule)
    );

    create table sync_command (
        id uuid not null,
        created_at timestamp(6) with time zone not null,
        updated_at timestamp(6) with time zone not null,
        version bigint not null,
        base_version bigint,
        client_command_id varchar(255) not null unique,
        client_id varchar(255),
        device_id varchar(255),
        entity_id varchar(255) not null,
        entity_type varchar(48) not null,
        establishment_code varchar(255),
        payload_json text,
        processed_at timestamp(6) with time zone,
        reason text,
        result_json text,
        server_timestamp timestamp(6) with time zone not null,
        session_id uuid,
        status varchar(24) not null check (status in ('RECEIVED','APPLIED','QUARANTINED','REJECTED')),
        user_id uuid,
        primary key (id)
    );

    create table ue (
        id uuid not null,
        created_at timestamp(6) with time zone not null,
        updated_at timestamp(6) with time zone not null,
        version bigint not null,
        active boolean not null,
        code varchar(255) not null,
        credits numeric(8,2) not null,
        label varchar(255) not null,
        level integer not null,
        semester_code varchar(16) not null,
        establishment_id uuid not null,
        programme_id uuid,
        primary key (id),
        constraint uk_ue_establishment_code unique (establishment_id, code)
    );

    create index idx_assignment_user 
       on assignment (user_id);

    create index idx_assignment_establishment 
       on assignment (establishment_id);

    create index idx_assignment_validity 
       on assignment (valid_from, valid_to);

    create index idx_audit_created 
       on audit_event (created_at);

    create index idx_audit_actor 
       on audit_event (actor_email, action);

    create index idx_audit_object 
       on audit_event (object_type, object_id);

    create index idx_audit_establishment 
       on audit_event (establishment_code);

    alter table if exists academic_level 
       add constraint FKe3fnmpyggkwn53ery1cdkoq7i 
       foreign key (programme_id) 
       references programme;

    alter table if exists assignment 
       add constraint FKgmsdv6ug9abid0gkm0e8eir60 
       foreign key (establishment_id) 
       references establishment;

    alter table if exists assignment 
       add constraint FK90vsrx78n7k7tjr42g7xx6hmy 
       foreign key (role_id) 
       references role;

    alter table if exists assignment 
       add constraint FK2k9qniavaa2ypuggpo4g4gtlh 
       foreign key (user_id) 
       references app_user;

    alter table if exists class_group 
       add constraint FKn7ao4a7r2b0t3la6kxuxsh6kp 
       foreign key (academic_year_id) 
       references academic_year;

    alter table if exists class_group 
       add constraint FKtf505e69lxxfqnsu43535e3up 
       foreign key (level_id) 
       references academic_level;

    alter table if exists cycle 
       add constraint FKnvij018xou8b0gbp8hj4nxplm 
       foreign key (establishment_id) 
       references establishment;

    alter table if exists deliberation_result 
       add constraint FKaxvtx1ngcjij9q1hif59sxr6c 
       foreign key (session_id) 
       references deliberation_session;

    alter table if exists deliberation_result 
       add constraint FKbjbe3lvkyxb1j7yxuj2bxa4v0 
       foreign key (student_id) 
       references student;

    alter table if exists deliberation_session 
       add constraint FK5qx8rxi3filalnpe1nd6xgce7 
       foreign key (academic_year_id) 
       references academic_year;

    alter table if exists deliberation_session 
       add constraint FKgjt6g5jlsmdtbwtn7wd21202d 
       foreign key (establishment_id) 
       references establishment;

    alter table if exists document 
       add constraint FKgrb0n5pwrbqv61n0qecg3udy7 
       foreign key (session_id) 
       references deliberation_session;

    alter table if exists ec 
       add constraint FKegh1lm3dclf3kumbu1d08mkrb 
       foreign key (ue_id) 
       references ue;

    alter table if exists enrollment 
       add constraint FKi2c80igmdt44huydp7gv09khn 
       foreign key (academic_year_id) 
       references academic_year;

    alter table if exists enrollment 
       add constraint FKd9kd9e0f56d6gj9t11ue5v4og 
       foreign key (programme_id) 
       references programme;

    alter table if exists enrollment 
       add constraint FKio7fsy3vhvfgv7c0gjk15nyk4 
       foreign key (student_id) 
       references student;

    alter table if exists evaluation 
       add constraint FK4pkk0npuwgg8ab93l03n8clc6 
       foreign key (type_id) 
       references evaluation_type;

    alter table if exists evaluation 
       add constraint FKlbbtp9obo8gstoux8iriirmou 
       foreign key (ue_id) 
       references ue;

    alter table if exists grade 
       add constraint FK9ij0rw8b0yef2c6nnx6ja32ef 
       foreign key (enrollment_id) 
       references enrollment;

    alter table if exists grade 
       add constraint FKa4nwubgko37ib9ptm5gh3pwye 
       foreign key (evaluation_id) 
       references evaluation;

    alter table if exists grade 
       add constraint FK5secqnjjwgh9wxk4h1xwgj1n0 
       foreign key (student_id) 
       references student;

    alter table if exists import_batch 
       add constraint FK7egqui43khh2832tphu3jwex6 
       foreign key (academic_year_id) 
       references academic_year;

    alter table if exists import_batch 
       add constraint FK2ludy31n8xjfhmxfnwswxgh5p 
       foreign key (establishment_id) 
       references establishment;

    alter table if exists import_row 
       add constraint FKtrgiolskt24db7ju29gbncefw 
       foreign key (batch_id) 
       references import_batch;

    alter table if exists programme 
       add constraint FKo7w175yoxfx3s6mre161ocbdn 
       foreign key (cycle_id) 
       references cycle;

    alter table if exists role_permission 
       add constraint FKf8yllw1ecvwqy3ehyxawqa1qp 
       foreign key (permission_id) 
       references permission;

    alter table if exists role_permission 
       add constraint FKa6jx8n8xkesmjmv6jqug6bg68 
       foreign key (role_id) 
       references role;

    alter table if exists rule_condition 
       add constraint FKlack2qcjqj9f2nm8454tp8bsb 
       foreign key (rule_version_id) 
       references rule_version;

    alter table if exists rule_definition 
       add constraint FK4x3vqnihoib28ht5o60e3mhg6 
       foreign key (establishment_id) 
       references establishment;

    alter table if exists rule_version 
       add constraint FKafp21p6qxh3ikuoah9glc0pqb 
       foreign key (rule_id) 
       references rule_definition;

    alter table if exists speciality 
       add constraint FK8oothoj3pvcspahywlrm67m90 
       foreign key (programme_id) 
       references programme;

    alter table if exists student 
       add constraint FKqymaypqqdnmrd47hdbhg5dc7b 
       foreign key (establishment_id) 
       references establishment;

    alter table if exists student 
       add constraint FKckvgrovvrhqo9j10sstydambp 
       foreign key (programme_id) 
       references programme;

    alter table if exists ue 
       add constraint FK6i4or1h67lg2ov7y7uktteyhq 
       foreign key (establishment_id) 
       references establishment;

    alter table if exists ue 
       add constraint FK2mkd5jj44wk3hdex38i2qtixt 
       foreign key (programme_id) 
       references programme;

-- Append-only audit journal: defence in depth on top of @Immutable and grants.
create or replace function audit_event_append_only() returns trigger as $$
begin
    raise exception 'audit_event is append-only';
end;
$$ language plpgsql;

drop trigger if exists trg_audit_event_append_only on audit_event;
create trigger trg_audit_event_append_only
    before update or delete on audit_event
    for each row execute function audit_event_append_only();

do $$
begin
    if exists (select 1 from pg_roles where rolname = 'delibera_app') then
        revoke update, delete on audit_event from delibera_app;
        grant select, insert on audit_event to delibera_app;
    end if;
    revoke update, delete on audit_event from public;
end
$$;
