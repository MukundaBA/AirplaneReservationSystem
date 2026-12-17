export type FieldKind =
  'text' | 'number' | 'date' | 'datetime-local' | 'email' | 'textarea' | 'relation' | 'list';

export interface ResourceField {
  key: string;
  label: string;
  kind?: FieldKind;
  required?: boolean;
  options?: string[];
  resource?: string;
  idKey?: string;
  labelKey?: string;
  optional?: boolean;
  hint?: string;
  readonly?: boolean;
}

export interface ResourceConfig {
  key: string;
  label: string;
  singular: string;
  idKey: string;
  description: string;
  fields: ResourceField[];
  composite?: boolean;
  compositeKeys?: [string, string];
  deletionPolicy?: 'conditional' | 'protected' | 'workflow';
}

const relation = (
  key: string,
  label: string,
  resource: string,
  idKey: string,
  labelKey: string,
  optional = false,
): ResourceField => ({
  key,
  label,
  kind: 'relation',
  resource,
  idKey,
  labelKey,
  required: !optional,
  optional,
});
const text = (key: string, label: string, required = false, hint?: string): ResourceField => ({
  key,
  label,
  kind: 'text',
  required,
  hint,
});
const number = (key: string, label: string, required = false): ResourceField => ({
  key,
  label,
  kind: 'number',
  required,
});
const date = (key: string, label: string, required = false, datetime = false): ResourceField => ({
  key,
  label,
  kind: datetime ? 'datetime-local' : 'date',
  required,
});
const select = (
  key: string,
  label: string,
  options: string[],
  required = false,
): ResourceField => ({ key, label, kind: 'text', options, required });

export const RESOURCES: ResourceConfig[] = [
  {
    key: 'passengers',
    label: 'Passengers',
    singular: 'passenger',
    idKey: 'passengerId',
    description: 'Passenger identity and contact records.',
    fields: [
      text('firstName', 'First name', true),
      text('middleName', 'Middle name'),
      text('lastName', 'Last name', true),
      date('dateOfBirth', 'Date of birth', true),
      select('gender', 'Gender', ['Female', 'Male', 'Non-binary', 'Prefer not to say']),
      text('street', 'Street'),
      text('city', 'City'),
      text('state', 'State'),
      text('postalCode', 'Postal code'),
      text('country', 'Country'),
      text('passportNumber', 'Passport number'),
      {
        key: 'phoneNumbers',
        label: 'Phone numbers',
        kind: 'list',
        hint: 'Separate multiple numbers with commas.',
      },
      {
        key: 'emailAddresses',
        label: 'Email addresses',
        kind: 'list',
        hint: 'Separate multiple addresses with commas.',
      },
    ],
  },
  {
    key: 'airports',
    label: 'Airports',
    singular: 'airport',
    idKey: 'airportId',
    description: 'Airport directory used by flight schedules.',
    fields: [
      text('airportCode', 'Airport code', true),
      text('airportName', 'Airport name', true),
      text('city', 'City', true),
      text('state', 'State'),
      text('country', 'Country', true),
    ],
  },
  {
    key: 'terminals',
    label: 'Terminals',
    singular: 'terminal',
    idKey: 'terminalId',
    description: 'Terminal records linked to an airport.',
    fields: [
      relation('airport', 'Airport', 'airports', 'airportId', 'airportName'),
      text('terminalName', 'Terminal name', true),
      text('terminalNumber', 'Terminal number'),
      select('terminalType', 'Terminal type', ['Domestic', 'International', 'Mixed']),
    ],
  },
  {
    key: 'aircraft',
    label: 'Aircraft',
    singular: 'aircraft',
    idKey: 'aircraftId',
    description: 'Aircraft types and fleet registrations.',
    fields: [
      text('registrationNumber', 'Registration number', true),
      text('aircraftModel', 'Aircraft model', true),
      text('manufacturer', 'Manufacturer'),
      number('manufacturingYear', 'Manufacturing year'),
      number('seatingCapacity', 'Seating capacity'),
    ],
  },
  {
    key: 'seats',
    label: 'Seats',
    singular: 'seat',
    idKey: 'seatId',
    description: 'Seat inventory organized by aircraft.',
    fields: [
      relation('aircraft', 'Aircraft', 'aircraft', 'aircraftId', 'registrationNumber'),
      text('seatNumber', 'Seat number', true),
      select('seatClass', 'Cabin class', ['Economy', 'Premium Economy', 'Business', 'First'], true),
      select('seatType', 'Seat type', ['Window', 'Middle', 'Aisle']),
    ],
  },
  {
    key: 'flights',
    label: 'Flights',
    singular: 'flight',
    idKey: 'flightId',
    description: 'Scheduled routes, times and aircraft assignments.',
    fields: [
      relation('aircraft', 'Aircraft', 'aircraft', 'aircraftId', 'registrationNumber'),
      relation('departureAirport', 'Departure airport', 'airports', 'airportId', 'airportCode'),
      relation('arrivalAirport', 'Arrival airport', 'airports', 'airportId', 'airportCode'),
      relation(
        'departureTerminal',
        'Departure terminal',
        'terminals',
        'terminalId',
        'terminalName',
        true,
      ),
      relation(
        'arrivalTerminal',
        'Arrival terminal',
        'terminals',
        'terminalId',
        'terminalName',
        true,
      ),
      text('flightNumber', 'Flight number', true),
      number('baseFare', 'Base fare (INR)', true),
      date('departureDatetime', 'Departure date and time', true, true),
      date('arrivalDatetime', 'Arrival date and time', true, true),
      select(
        'flightStatus',
        'Flight status',
        ['Scheduled', 'Boarding', 'Departed', 'Arrived', 'Delayed', 'Cancelled'],
        true,
      ),
    ],
  },
  {
    key: 'bookings',
    label: 'Bookings',
    singular: 'booking',
    idKey: 'bookingId',
    description: 'Booking drafts and current customer completion/payment state.',
    deletionPolicy: 'workflow',
    fields: [
      { ...number('bookingId', 'Booking ID'), readonly: true },
      { ...text('pnrCode', 'Booking reference (PNR)'), readonly: true },
      {
        ...date('bookingDate', 'Booking date and time', false, true),
        hint: 'Optional for a new draft; if omitted, the backend uses the current date and time.',
      },
      {
        ...relation('ownerUser', 'Booking owner', 'admin/customers', 'userId', 'fullName', true),
        hint: 'Optional on creation. Existing owners can be changed only while the draft is eligible; use the Assign owner row action.',
      },
      {
        ...select('bookingStatus', 'Booking status', ['Confirmed', 'Pending', 'Cancelled']),
        readonly: true,
        hint: 'Status is managed by the reservation workflow. New admin records are Pending drafts.',
      },
      { ...text('completionState', 'Completion state'), readonly: true },
      {
        ...number('totalAmount', 'Total amount (INR)'),
        readonly: true,
        hint: 'Fare is calculated by the booking workflow and cannot be changed here.',
      },
    ],
  },
  {
    key: 'booking-passengers',
    label: 'Booking passengers',
    singular: 'booking passenger link',
    idKey: 'passengerSequence',
    description: 'Composite-key links between a booking and its passengers.',
    composite: true,
    compositeKeys: ['bookingId', 'passengerId'],
    fields: [
      relation('booking', 'Booking', 'bookings', 'bookingId', 'pnrCode'),
      relation('passenger', 'Passenger', 'passengers', 'passengerId', 'lastName'),
      {
        ...number('passengerSequence', 'Passenger sequence', true),
        hint: 'Use a whole number from 1 to 9; each number can appear once per booking.',
      },
      select('passengerType', 'Passenger type', ['Adult', 'Child', 'Infant'], true),
      { key: 'specialRequest', label: 'Special request', kind: 'textarea', hint: 'Up to 255 characters.' },
    ],
  },
  {
    key: 'tickets',
    label: 'Tickets',
    singular: 'ticket',
    idKey: 'ticketId',
    description: 'Issued travel documents for a passenger and flight.',
    deletionPolicy: 'protected',
    fields: [
      { ...relation('booking', 'Booking', 'bookings', 'bookingId', 'pnrCode'), readonly: true },
      {
        ...relation('passenger', 'Passenger', 'passengers', 'passengerId', 'lastName'),
        readonly: true,
      },
      { ...relation('flight', 'Flight', 'flights', 'flightId', 'flightNumber'), readonly: true },
      { ...relation('seat', 'Seat', 'seats', 'seatId', 'seatNumber', true), readonly: true },
      { ...text('seatNumberSnapshot', 'Previous seat'), readonly: true },
      { ...text('ticketNumber', 'Ticket number', true), readonly: true },
      date('issueDate', 'Issue date and time', false, true),
      select('ticketStatus', 'Ticket status', ['Issued', 'Confirmed', 'Cancelled', 'Used'], true),
      { ...number('fareAmount', 'Fare amount'), readonly: true },
    ],
  },
  {
    key: 'payments',
    label: 'Payments',
    singular: 'payment record',
    idKey: 'paymentId',
    description:
      'Payment records. The backend stores records only and does not process transactions.',
    deletionPolicy: 'protected',
    fields: [
      relation('booking', 'Booking', 'bookings', 'bookingId', 'pnrCode'),
      date('paymentDate', 'Payment date and time', false, true),
      number('paymentAmount', 'Payment amount', true),
      select(
        'paymentMethod',
        'Payment method',
        ['UPI', 'Card', 'Net banking', 'Cash', 'Demo'],
        true,
      ),
      select(
        'paymentStatus',
        'Payment status',
        ['Demo only', 'Pending', 'Successful', 'Failed', 'Refunded'],
        true,
      ),
      text('transactionReference', 'Transaction reference'),
    ],
  },
  {
    key: 'baggage',
    label: 'Baggage',
    singular: 'baggage record',
    idKey: 'baggageId',
    description: 'Baggage records attached to issued tickets.',
    fields: [
      relation('ticket', 'Ticket', 'tickets', 'ticketId', 'ticketNumber'),
      select('baggageType', 'Baggage type', ['Cabin', 'Checked-in', 'Special'], true),
      number('totalWeight', 'Total weight (kg)'),
      select(
        'baggageStatus',
        'Baggage status',
        ['Accepted', 'Tagged', 'Loaded', 'Delivered', 'Held'],
        true,
      ),
    ],
  },
  {
    key: 'checkins',
    label: 'Check-ins',
    singular: 'check-in',
    idKey: 'checkinId',
    description: 'Check-in records and boarding group assignments.',
    deletionPolicy: 'protected',
    fields: [
      relation('ticket', 'Ticket', 'tickets', 'ticketId', 'ticketNumber'),
      date('checkinDatetime', 'Check-in date and time', false, true),
      select('checkinMethod', 'Check-in method', ['Web', 'Counter', 'Kiosk'], true),
      select('checkinStatus', 'Check-in status', ['Completed', 'Pending', 'Cancelled'], true),
      text('boardingGroup', 'Boarding group'),
    ],
  },
  {
    key: 'cancellations',
    label: 'Cancellations & refunds',
    singular: 'cancellation',
    idKey: 'cancellationId',
    description: 'Cancellation and refund records associated with bookings.',
    deletionPolicy: 'protected',
    fields: [
      relation('booking', 'Booking', 'bookings', 'bookingId', 'pnrCode'),
      date('cancellationDate', 'Cancellation date and time', false, true),
      { key: 'cancellationReason', label: 'Cancellation reason', kind: 'textarea' },
      number('refundAmount', 'Refund amount'),
      select(
        'refundStatus',
        'Refund status',
        ['Requested', 'Processing', 'Completed', 'Rejected'],
        true,
      ),
    ],
  },
  {
    key: 'baggage-items',
    label: 'Baggage items',
    singular: 'baggage item',
    idKey: 'baggageSequence',
    description: 'Item-level records use a composite key and cannot be updated through this API.',
    composite: true,
    compositeKeys: ['baggageId', 'baggageSequence'],
    fields: [
      relation('baggage', 'Baggage', 'baggage', 'baggageId', 'baggageId'),
      number('baggageSequence', 'Item sequence', true),
      number('weight', 'Weight (kg)', true),
      select('baggageCategory', 'Category', ['Cabin', 'Checked-in', 'Special'], true),
      select(
        'baggageItemStatus',
        'Item status',
        ['Tagged', 'Accepted', 'Loaded', 'Delivered'],
        true,
      ),
    ],
  },
  {
    key: 'notifications',
    label: 'Notifications',
    singular: 'notification',
    idKey: 'notificationId',
    description: 'Notification records from the backend database.',
    fields: [
      relation('passenger', 'Passenger', 'passengers', 'passengerId', 'lastName'),
      relation('booking', 'Booking', 'bookings', 'bookingId', 'pnrCode', true),
      select(
        'notificationType',
        'Notification type',
        ['BookingConfirmation', 'CheckIn', 'FlightUpdate', 'Baggage', 'General'],
        true,
      ),
      { key: 'notificationMessage', label: 'Message', kind: 'textarea', required: true },
      date('notificationDate', 'Notification date and time', false, true),
      select('notificationStatus', 'Status', ['Pending', 'Sent', 'Failed', 'Read'], true),
      select('deliveryMethod', 'Delivery method', ['Email', 'SMS', 'In-app'], true),
    ],
  },
];

export const resourceByKey = (key: string): ResourceConfig | undefined =>
  RESOURCES.find((item) => item.key === key);
