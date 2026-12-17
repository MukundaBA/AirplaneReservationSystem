import { Airport } from './airport.model';
import { Flight } from './flight.model';

export interface Passenger {
  passengerId?: number;
  firstName: string;
  middleName?: string | null;
  lastName: string;
  dateOfBirth: string;
  gender?: string | null;
  street?: string | null;
  city?: string | null;
  state?: string | null;
  postalCode?: string | null;
  country?: string | null;
  passportNumber?: string | null;
  phoneNumbers: string[];
  emailAddresses: string[];
  age?: number | null;
}

export interface Terminal {
  terminalId?: number;
  airport: Pick<Airport, 'airportId'>;
  terminalName?: string | null;
  terminalNumber?: string | null;
  terminalType?: string | null;
}

export interface Aircraft {
  aircraftId?: number;
  registrationNumber: string;
  aircraftModel: string;
  manufacturer?: string | null;
  manufacturingYear?: number | null;
  seatingCapacity?: number | null;
}

export interface Seat {
  seatId?: number;
  aircraft: Pick<Aircraft, 'aircraftId'>;
  seatNumber: string;
  seatClass?: string | null;
  seatType?: string | null;
}

export interface Booking {
  bookingId?: number;
  pnrCode: string;
  bookingDate?: string | null;
  bookingStatus?: string | null;
  totalAmount?: number | null;
}

export interface BookingPassenger {
  booking: Pick<Booking, 'bookingId'>;
  passenger: Pick<Passenger, 'passengerId'>;
  passengerSequence?: number | null;
  passengerType?: string | null;
  specialRequest?: string | null;
}

export interface Ticket {
  ticketId?: number;
  booking: Pick<Booking, 'bookingId'>;
  passenger: Pick<Passenger, 'passengerId'>;
  flight: Pick<Flight, 'flightId'>;
  seat?: Pick<Seat, 'seatId'> | null;
  seatNumberSnapshot?: string | null;
  ticketNumber?: string | null;
  issueDate?: string | null;
  ticketStatus?: string | null;
  fareAmount?: number | null;
}

export interface BookingTravelerInput {
  seatId: number;
  firstName: string;
  middleName?: string;
  lastName: string;
  dateOfBirth: string;
  gender?: string;
  email: string;
  phoneNumber: string;
  passportNumber?: string;
  passengerType: 'Adult' | 'Child' | 'Infant';
}

export interface BookingRequest {
  flightId: number;
  passengers: BookingTravelerInput[];
}

export interface DraftBookingCompletionRequest {
  flightId: number;
  passengers: { passengerId: number; seatId: number }[];
}

export interface SeatAvailability extends Seat {
  aircraftId: number;
  available: boolean;
}

export interface BookingDetails {
  bookingId: number;
  pnrCode: string;
  bookingDate: string;
  bookingStatus: string;
  totalAmount: number;
  flight: {
    flightId: number;
    flightNumber: string;
    departureAirportCode: string;
    departureCity: string;
    arrivalAirportCode: string;
    arrivalCity: string;
    departureDatetime: string;
    arrivalDatetime: string;
    baseFare: number;
  } | null;
  passengers: {
    passengerId: number;
    firstName: string;
    middleName?: string | null;
    lastName: string;
    passengerType: string;
    ticketId?: number | null;
    ticketNumber?: string | null;
    ticketStatus?: string | null;
    seatNumber?: string | null;
    fareAmount?: number | null;
  }[];
}

export interface Payment {
  paymentId?: number;
  booking: Pick<Booking, 'bookingId'>;
  paymentDate?: string | null;
  paymentAmount?: number | null;
  paymentMethod?: string | null;
  paymentStatus?: string | null;
  transactionReference?: string | null;
}

export interface Baggage {
  baggageId?: number;
  ticket: Pick<Ticket, 'ticketId'>;
  baggageType?: string | null;
  totalWeight?: number | null;
  baggageStatus?: string | null;
}

export interface CheckIn {
  checkinId?: number;
  ticket: Pick<Ticket, 'ticketId'>;
  checkinDatetime?: string | null;
  checkinMethod?: string | null;
  checkinStatus?: string | null;
  boardingGroup?: string | null;
}

export interface CancellationRefund {
  cancellationId?: number;
  booking: Pick<Booking, 'bookingId'>;
  cancellationDate?: string | null;
  cancellationReason?: string | null;
  refundAmount?: number | null;
  refundStatus?: string | null;
}

export interface BaggageItem {
  baggage: Pick<Baggage, 'baggageId'>;
  baggageSequence: number;
  weight?: number | null;
  baggageCategory?: string | null;
  baggageItemStatus?: string | null;
}

export interface Notification {
  notificationId?: number;
  passenger: Pick<Passenger, 'passengerId'>;
  booking?: Pick<Booking, 'bookingId'> | null;
  notificationType?: string | null;
  notificationMessage?: string | null;
  notificationDate?: string | null;
  notificationStatus?: string | null;
  deliveryMethod?: string | null;
}

export type AirportRecord = Airport;
export type FlightRecord = Flight;
