import { Airport } from './airport.model';

export interface AircraftSummary {
  aircraftId: number;
  aircraftModel?: string;
  manufacturer?: string;
  registrationNumber?: string;
  seatingCapacity?: number;
}

export interface TerminalSummary {
  terminalId: number;
  terminalName?: string;
  terminalNumber?: string;
}

export interface Flight {
  flightId: number;
  flightNumber: string;
  aircraft: AircraftSummary;
  departureAirport: Airport;
  arrivalAirport: Airport;
  departureTerminal?: TerminalSummary | null;
  arrivalTerminal?: TerminalSummary | null;
  departureDatetime: string;
  arrivalDatetime: string;
  flightStatus?: string;
  baseFare?: number | null;
  flightDurationMinutes?: number | null;
}
