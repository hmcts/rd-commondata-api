INSERT INTO flag_details (id, flag_code, value_en, value_cy, category_id, mrd_created_time, mrd_updated_time, mrd_deleted_time) VALUES
(86,'PF0021','Potentially Violent Person','',2,'2022-11-24 10:45:00','2022-11-24 10:45:00',NULL),
(87,'PF0022','Party Abroad','',2,'2022-11-24 10:45:00','2022-11-24 10:45:00',NULL),
(88,'CF0015','High Profile Case','',1,'2022-11-24 10:45:00','2022-11-24 10:45:00',NULL),
(89,'PF0023','Barring Order','',2,'2022-11-24 10:45:00','2022-11-24 10:45:00',NULL);

UPDATE flag_details
SET value_en = 'Hearing Enhancement System (Hearing/Induction Loop, Infrared Receiver)'
WHERE flag_code = 'RA0009';

INSERT INTO flag_service (id, service_id, hearing_relevant, request_reason, flag_code)
VALUES
    (17, 'AAA1', false, false, 'RA0043'),
    (18, 'AAA1', false, false, 'RA0044'),
    (19, 'AAA1', false, false, 'RA0045');

COMMIT;
