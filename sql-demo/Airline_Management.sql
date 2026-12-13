
-- =====================================================
-- AIRLINE RESERVATION MANAGEMENT SYSTEM
-- DATABASE CREATION + SAMPLE DATA INSERTION
-- =====================================================

CREATE DATABASE IF NOT EXISTS airline_demo_db;
USE airline_demo_db;

SET FOREIGN_KEY_CHECKS = 0;

DROP TABLE IF EXISTS notification;
DROP TABLE IF EXISTS baggage_item;
DROP TABLE IF EXISTS cancellation_refund;
DROP TABLE IF EXISTS check_in;
DROP TABLE IF EXISTS baggage;
DROP TABLE IF EXISTS payment;
DROP TABLE IF EXISTS ticket;
DROP TABLE IF EXISTS booking_passenger;
DROP TABLE IF EXISTS booking;
DROP TABLE IF EXISTS flight;
DROP TABLE IF EXISTS seat;
DROP TABLE IF EXISTS aircraft;
DROP TABLE IF EXISTS terminal;
DROP TABLE IF EXISTS airport;
DROP TABLE IF EXISTS passenger_emails;
DROP TABLE IF EXISTS passenger_phones;
DROP TABLE IF EXISTS passenger;

SET FOREIGN_KEY_CHECKS = 1;

-- =====================================================
-- 1. PASSENGER
-- =====================================================

CREATE TABLE passenger (
    passenger_id BIGINT PRIMARY KEY AUTO_INCREMENT,
    first_name VARCHAR(50) NOT NULL,
    middle_name VARCHAR(50),
    last_name VARCHAR(50) NOT NULL,
    date_of_birth DATE NOT NULL,
    gender VARCHAR(15),
    street VARCHAR(150),
    city VARCHAR(50),
    state VARCHAR(50),
    postal_code VARCHAR(15),
    country VARCHAR(50),
    passport_number VARCHAR(30) UNIQUE
);

CREATE TABLE passenger_phones (
    passenger_id BIGINT NOT NULL,
    phone_number VARCHAR(20) NOT NULL,
    PRIMARY KEY (passenger_id, phone_number),
    FOREIGN KEY (passenger_id)
        REFERENCES passenger(passenger_id)
        ON DELETE CASCADE
);

CREATE TABLE passenger_emails (
    passenger_id BIGINT NOT NULL,
    email_address VARCHAR(100) NOT NULL,
    PRIMARY KEY (passenger_id, email_address),
    FOREIGN KEY (passenger_id)
        REFERENCES passenger(passenger_id)
        ON DELETE CASCADE
);

-- =====================================================
-- 2. AIRPORT
-- =====================================================

CREATE TABLE airport (
    airport_id BIGINT PRIMARY KEY AUTO_INCREMENT,
    airport_code VARCHAR(10) NOT NULL UNIQUE,
    airport_name VARCHAR(100) NOT NULL,
    city VARCHAR(50),
    state VARCHAR(50),
    country VARCHAR(50)
);

-- =====================================================
-- 3. TERMINAL
-- =====================================================

CREATE TABLE terminal (
    terminal_id BIGINT PRIMARY KEY AUTO_INCREMENT,
    airport_id BIGINT NOT NULL,
    terminal_name VARCHAR(50),
    terminal_number VARCHAR(10),
    terminal_type VARCHAR(30),
    FOREIGN KEY (airport_id)
        REFERENCES airport(airport_id)
);

-- =====================================================
-- 4. AIRCRAFT
-- =====================================================

CREATE TABLE aircraft (
    aircraft_id BIGINT PRIMARY KEY AUTO_INCREMENT,
    registration_number VARCHAR(30) NOT NULL UNIQUE,
    aircraft_model VARCHAR(50),
    manufacturer VARCHAR(50),
    manufacturing_year INT,
    seating_capacity INT
);

-- =====================================================
-- 5. SEAT
-- =====================================================

CREATE TABLE seat (
    seat_id BIGINT PRIMARY KEY AUTO_INCREMENT,
    aircraft_id BIGINT NOT NULL,
    seat_number VARCHAR(10) NOT NULL,
    seat_class VARCHAR(30),
    seat_type VARCHAR(30),
    UNIQUE (aircraft_id, seat_number),
    FOREIGN KEY (aircraft_id)
        REFERENCES aircraft(aircraft_id)
);

-- =====================================================
-- 6. FLIGHT
-- =====================================================

CREATE TABLE flight (
    flight_id BIGINT PRIMARY KEY AUTO_INCREMENT,
    aircraft_id BIGINT NOT NULL,
    departure_airport_id BIGINT NOT NULL,
    arrival_airport_id BIGINT NOT NULL,
    departure_terminal_id BIGINT,
    arrival_terminal_id BIGINT,
    flight_number VARCHAR(20) NOT NULL,
    departure_datetime DATETIME NOT NULL,
    arrival_datetime DATETIME NOT NULL,
    flight_status VARCHAR(30),

    FOREIGN KEY (aircraft_id)
        REFERENCES aircraft(aircraft_id),
    FOREIGN KEY (departure_airport_id)
        REFERENCES airport(airport_id),
    FOREIGN KEY (arrival_airport_id)
        REFERENCES airport(airport_id),
    FOREIGN KEY (departure_terminal_id)
        REFERENCES terminal(terminal_id),
    FOREIGN KEY (arrival_terminal_id)
        REFERENCES terminal(terminal_id),

    CHECK (arrival_datetime > departure_datetime)
);

-- =====================================================
-- 7. BOOKING
-- =====================================================

CREATE TABLE booking (
    booking_id BIGINT PRIMARY KEY AUTO_INCREMENT,
    pnr_code VARCHAR(20) NOT NULL UNIQUE,
    booking_date DATETIME,
    booking_status VARCHAR(30),
    total_amount DECIMAL(12,2)
);

-- =====================================================
-- 8. BOOKING_PASSENGER
-- =====================================================

CREATE TABLE booking_passenger (
    booking_id BIGINT NOT NULL,
    passenger_id BIGINT NOT NULL,
    passenger_sequence INT,
    passenger_type VARCHAR(30),
    special_request VARCHAR(255),

    PRIMARY KEY (booking_id, passenger_id),

    FOREIGN KEY (booking_id)
        REFERENCES booking(booking_id),
    FOREIGN KEY (passenger_id)
        REFERENCES passenger(passenger_id)
);

-- =====================================================
-- 9. TICKET
-- =====================================================

CREATE TABLE ticket (
    ticket_id BIGINT PRIMARY KEY AUTO_INCREMENT,
    booking_id BIGINT NOT NULL,
    passenger_id BIGINT NOT NULL,
    flight_id BIGINT NOT NULL,
    seat_id BIGINT NOT NULL,
    ticket_number VARCHAR(30) NOT NULL UNIQUE,
    issue_date DATETIME,
    ticket_status VARCHAR(30),
    fare_amount DECIMAL(12,2),

    UNIQUE (flight_id, seat_id),

    FOREIGN KEY (booking_id)
        REFERENCES booking(booking_id),
    FOREIGN KEY (passenger_id)
        REFERENCES passenger(passenger_id),
    FOREIGN KEY (flight_id)
        REFERENCES flight(flight_id),
    FOREIGN KEY (seat_id)
        REFERENCES seat(seat_id)
);

-- =====================================================
-- 10. PAYMENT
-- =====================================================

CREATE TABLE payment (
    payment_id BIGINT PRIMARY KEY AUTO_INCREMENT,
    booking_id BIGINT NOT NULL,
    payment_date DATETIME,
    payment_amount DECIMAL(12,2),
    payment_method VARCHAR(30),
    payment_status VARCHAR(30),
    transaction_reference VARCHAR(50),

    FOREIGN KEY (booking_id)
        REFERENCES booking(booking_id)
);

-- =====================================================
-- 11. BAGGAGE
-- =====================================================

CREATE TABLE baggage (
    baggage_id BIGINT PRIMARY KEY AUTO_INCREMENT,
    ticket_id BIGINT NOT NULL,
    baggage_type VARCHAR(30),
    total_weight DECIMAL(8,2),
    baggage_status VARCHAR(30),

    FOREIGN KEY (ticket_id)
        REFERENCES ticket(ticket_id)
);

-- =====================================================
-- 12. CHECK_IN
-- =====================================================

CREATE TABLE check_in (
    checkin_id BIGINT PRIMARY KEY AUTO_INCREMENT,
    ticket_id BIGINT NOT NULL UNIQUE,
    checkin_datetime DATETIME,
    checkin_method VARCHAR(30),
    checkin_status VARCHAR(30),
    boarding_group VARCHAR(10),

    FOREIGN KEY (ticket_id)
        REFERENCES ticket(ticket_id)
);

-- =====================================================
-- 13. CANCELLATION_REFUND
-- =====================================================

CREATE TABLE cancellation_refund (
    cancellation_id BIGINT PRIMARY KEY AUTO_INCREMENT,
    booking_id BIGINT NOT NULL UNIQUE,
    cancellation_date DATETIME,
    cancellation_reason VARCHAR(255),
    refund_amount DECIMAL(12,2),
    refund_status VARCHAR(30),

    FOREIGN KEY (booking_id)
        REFERENCES booking(booking_id)
);

-- =====================================================
-- 14. BAGGAGE_ITEM (WEAK ENTITY)
-- =====================================================

CREATE TABLE baggage_item (
    baggage_id BIGINT NOT NULL,
    baggage_sequence INT NOT NULL,
    weight DECIMAL(8,2),
    baggage_category VARCHAR(30),
    baggage_item_status VARCHAR(30),

    PRIMARY KEY (baggage_id, baggage_sequence),

    FOREIGN KEY (baggage_id)
        REFERENCES baggage(baggage_id)
        ON DELETE CASCADE
);

-- =====================================================
-- 15. NOTIFICATION
-- =====================================================

CREATE TABLE notification (
    notification_id BIGINT PRIMARY KEY AUTO_INCREMENT,
    passenger_id BIGINT NOT NULL,
    booking_id BIGINT,
    notification_type VARCHAR(50),
    notification_message TEXT,
    notification_date DATETIME,
    notification_status VARCHAR(30),
    delivery_method VARCHAR(30),

    FOREIGN KEY (passenger_id)
        REFERENCES passenger(passenger_id),
    FOREIGN KEY (booking_id)
        REFERENCES booking(booking_id)
);

-- =====================================================
-- SAMPLE DATA INSERTION
-- =====================================================

-- PASSENGERS

INSERT INTO passenger
(first_name, middle_name, last_name, date_of_birth,
 gender, street, city, state, postal_code, country, passport_number)
VALUES
('Rahul', 'Kumar', 'Sharma', '1998-05-12',
 'Male', 'MG Road', 'Bengaluru', 'Karnataka', '560001', 'India', 'P10001'),
('Priya', NULL, 'Reddy', '2000-08-20',
 'Female', 'Jubilee Hills', 'Hyderabad', 'Telangana', '500033', 'India', 'P10002'),
('Arjun', 'Raj', 'Mehta', '1995-02-10',
 'Male', 'Andheri West', 'Mumbai', 'Maharashtra', '400058', 'India', 'P10003'),
('Sneha', NULL, 'Iyer', '1999-11-15',
 'Female', 'Anna Nagar', 'Chennai', 'Tamil Nadu', '600040', 'India', 'P10004'),
('Amit', 'Singh', 'Verma', '1997-04-25',
 'Male', 'Connaught Place', 'Delhi', 'Delhi', '110001', 'India', 'P10005');

-- PASSENGER PHONE NUMBERS

INSERT INTO passenger_phones VALUES
(1, '9876543210'),
(1, '9123456780'),
(2, '9876501234'),
(3, '9988776655'),
(4, '9876123450'),
(5, '9123456789');

-- PASSENGER EMAIL ADDRESSES

INSERT INTO passenger_emails VALUES
(1, 'rahul@gmail.com'),
(1, 'rahul.work@gmail.com'),
(2, 'priya@gmail.com'),
(3, 'arjun@gmail.com'),
(4, 'sneha@gmail.com'),
(5, 'amit@gmail.com');

-- AIRPORTS

INSERT INTO airport
(airport_code, airport_name, city, state, country)
VALUES
('BLR', 'Kempegowda International Airport', 'Bengaluru', 'Karnataka', 'India'),
('DEL', 'Indira Gandhi International Airport', 'Delhi', 'Delhi', 'India'),
('BOM', 'Chhatrapati Shivaji Maharaj Airport', 'Mumbai', 'Maharashtra', 'India');

-- TERMINALS

INSERT INTO terminal
(airport_id, terminal_name, terminal_number, terminal_type)
VALUES
(1, 'Terminal 1', 'T1', 'Domestic'),
(1, 'Terminal 2', 'T2', 'International'),
(2, 'Terminal 3', 'T3', 'International'),
(3, 'Terminal 2', 'T2', 'Domestic');

-- AIRCRAFT

INSERT INTO aircraft
(registration_number, aircraft_model, manufacturer,
 manufacturing_year, seating_capacity)
VALUES
('VT-ABC', 'A320', 'Airbus', 2020, 180),
('VT-XYZ', 'B737', 'Boeing', 2021, 160);

-- SEATS

INSERT INTO seat
(aircraft_id, seat_number, seat_class, seat_type)
VALUES
(1, '1A', 'Business', 'Window'),
(1, '1B', 'Business', 'Middle'),
(1, '12A', 'Economy', 'Window'),
(1, '12B', 'Economy', 'Middle'),
(2, '10A', 'Economy', 'Window'),
(2, '10B', 'Economy', 'Middle');

-- FLIGHTS

INSERT INTO flight
(aircraft_id, departure_airport_id, arrival_airport_id,
 departure_terminal_id, arrival_terminal_id,
 flight_number, departure_datetime, arrival_datetime, flight_status)
VALUES
(1, 1, 2, 1, 3, 'AI101',
 '2026-12-15 08:00:00', '2026-12-15 10:45:00', 'SCHEDULED'),
(2, 2, 3, 3, 4, 'AI202',
 '2026-12-16 12:00:00', '2026-12-16 14:15:00', 'SCHEDULED'),
(1, 1, 3, 2, 4, 'AI303',
 '2026-12-17 16:00:00', '2026-12-17 18:00:00', 'SCHEDULED');

-- BOOKINGS

INSERT INTO booking
(pnr_code, booking_date, booking_status, total_amount)
VALUES
('PNR1001', '2026-12-10 10:00:00', 'CONFIRMED', 12000.00),
('PNR1002', '2026-12-10 11:00:00', 'CONFIRMED', 6500.00),
('PNR1003', '2026-12-10 12:00:00', 'CANCELLED', 8000.00);

-- BOOKING PASSENGERS

INSERT INTO booking_passenger
(booking_id, passenger_id, passenger_sequence, passenger_type, special_request)
VALUES
(1, 1, 1, 'Adult', 'Window seat'),
(1, 2, 2, 'Adult', 'Vegetarian meal'),
(2, 3, 1, 'Adult', 'None'),
(3, 4, 1, 'Adult', 'Wheelchair assistance');

-- TICKETS

INSERT INTO ticket
(booking_id, passenger_id, flight_id, seat_id,
 ticket_number, issue_date, ticket_status, fare_amount)
VALUES
(1, 1, 1, 1, 'TKT10001', '2026-12-10 10:05:00', 'CONFIRMED', 6000.00),
(1, 2, 1, 2, 'TKT10002', '2026-12-10 10:05:00', 'CONFIRMED', 6000.00),
(2, 3, 2, 5, 'TKT10003', '2026-12-10 11:05:00', 'CONFIRMED', 6500.00),
(3, 4, 3, 3, 'TKT10004', '2026-12-10 12:05:00', 'CANCELLED', 8000.00);

-- PAYMENTS

INSERT INTO payment
(booking_id, payment_date, payment_amount, payment_method,
 payment_status, transaction_reference)
VALUES
(1, '2026-12-10 10:10:00', 12000.00, 'UPI', 'SUCCESS', 'TXN1001'),
(2, '2026-12-10 11:10:00', 6500.00, 'Credit Card', 'SUCCESS', 'TXN1002'),
(3, '2026-12-10 12:10:00', 8000.00, 'Net Banking', 'SUCCESS', 'TXN1003');

-- BAGGAGE

INSERT INTO baggage
(ticket_id, baggage_type, total_weight, baggage_status)
VALUES
(1, 'Check-in', 20.00, 'Checked'),
(2, 'Check-in', 15.00, 'Checked'),
(3, 'Cabin', 7.00, 'Approved');

-- BAGGAGE ITEMS

INSERT INTO baggage_item
(baggage_id, baggage_sequence, weight, baggage_category, baggage_item_status)
VALUES
(1, 1, 12.00, 'Suitcase', 'Loaded'),
(1, 2, 8.00, 'Handbag', 'Loaded'),
(2, 1, 15.00, 'Suitcase', 'Loaded'),
(3, 1, 7.00, 'Backpack', 'Approved');

-- CHECK-IN

INSERT INTO check_in
(ticket_id, checkin_datetime, checkin_method, checkin_status, boarding_group)
VALUES
(1, '2026-12-14 18:00:00', 'Online', 'Completed', 'A'),
(3, '2026-12-15 20:00:00', 'Airport', 'Completed', 'B');

-- CANCELLATION AND REFUND

INSERT INTO cancellation_refund
(booking_id, cancellation_date, cancellation_reason,
 refund_amount, refund_status)
VALUES
(3, '2026-12-11 10:00:00',
 'Change in travel plans', 7000.00, 'Processed');

-- NOTIFICATIONS

INSERT INTO notification
(passenger_id, booking_id, notification_type, notification_message,
 notification_date, notification_status, delivery_method)
VALUES
(1, 1, 'Booking Confirmation',
 'Your booking PNR1001 is confirmed.',
 '2026-12-10 10:15:00', 'Sent', 'Email'),

(2, 1, 'Flight Reminder',
 'Your flight AI101 is scheduled.',
 '2026-12-14 09:00:00', 'Sent', 'SMS'),

(3, 2, 'Payment Confirmation',
 'Your payment was successful.',
 '2026-12-10 11:15:00', 'Sent', 'Email'),

(4, 3, 'Cancellation',
 'Your booking has been cancelled.',
 '2026-12-11 10:05:00', 'Sent', 'Email'),

(1, 1, 'Check-in Reminder',
 'Online check-in is available.',
 '2026-12-14 12:00:00', 'Pending', 'SMS');

-- =====================================================
-- FINAL VERIFICATION
-- =====================================================

SHOW TABLES;

SELECT 'Passenger' AS entity, COUNT(*) AS total FROM passenger
UNION ALL SELECT 'Airport', COUNT(*) FROM airport
UNION ALL SELECT 'Terminal', COUNT(*) FROM terminal
UNION ALL SELECT 'Aircraft', COUNT(*) FROM aircraft
UNION ALL SELECT 'Seat', COUNT(*) FROM seat
UNION ALL SELECT 'Flight', COUNT(*) FROM flight
UNION ALL SELECT 'Booking', COUNT(*) FROM booking
UNION ALL SELECT 'Booking_Passenger', COUNT(*) FROM booking_passenger
UNION ALL SELECT 'Ticket', COUNT(*) FROM ticket
UNION ALL SELECT 'Payment', COUNT(*) FROM payment
UNION ALL SELECT 'Baggage', COUNT(*) FROM baggage
UNION ALL SELECT 'Check_In', COUNT(*) FROM check_in
UNION ALL SELECT 'Cancellation_Refund', COUNT(*) FROM cancellation_refund
UNION ALL SELECT 'Baggage_Item', COUNT(*) FROM baggage_item
UNION ALL SELECT 'Notification', COUNT(*) FROM notification;

SELECT * FROM airport;
