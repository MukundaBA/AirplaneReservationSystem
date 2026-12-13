import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { ApiService } from './api.service';

export interface BoardingPass {
  boardingPassId:number; boardingPassNumber:string; pnr:string; ticketNumber:string; passengerName:string;
  flightNumber:string; departureAirport:string; departureCity:string; arrivalAirport:string; arrivalCity:string;
  departureDatetime:string; seatNumber:string|null; terminal:string; boardingGate:string; checkInStatus:string; issuedAt:string;
}
export interface PassengerCheckIn {
  ticketId:number; passengerName:string; ticketNumber:string; seatNumber:string|null; eligible:boolean; checkedIn:boolean; boardingPass:BoardingPass|null;
}
export interface BookingCheckIn {
  bookingId:number; pnr:string; bookingStatus:string; flightId:number|null; flightNumber:string|null;
  departureAirport:string|null; departureCity:string|null; arrivalAirport:string|null; arrivalCity:string|null;
  departureDatetime:string|null; paid:boolean; eligible:boolean; eligibilityMessage:string; passengers:PassengerCheckIn[];
}
export interface AdminManifestRow {
  ticketId:number; pnr:string; passengerName:string; ticketNumber:string; seatNumber:string|null;
  checkInStatus:string|null; boardingPassNumber:string|null; boardingGate:string|null;
}
export interface AdminCheckInRecord {
  checkInId:number; boardingPassId:number|null; boardingPassNumber:string|null; pnr:string; ticketNumber:string;
  passengerName:string; flightNumber:string; departureAirport:string; departureCity:string;
  arrivalAirport:string; arrivalCity:string; departureDatetime:string; seatNumber:string|null;
  terminal:string; boardingGate:string|null; checkInStatus:string|null; checkInDatetime:string; issuedAt:string|null;
}

@Injectable({providedIn:'root'})
export class CheckInService {
  private readonly api=inject(ApiService);
  mine():Observable<BookingCheckIn[]>{return this.api.getPath('check-in/mine');}
  booking(id:number):Observable<BookingCheckIn>{return this.api.getPath(`check-in/booking/${id}`);}
  checkIn(bookingId:number,ticketIds:number[]):Observable<BoardingPass[]>{return this.api.postPath(`check-in/${bookingId}`,{ticketIds});}
  boardingPasses():Observable<BoardingPass[]>{return this.api.getPath('boarding-passes/mine');}
  adminRecords(pnr:string,flight:string):Observable<AdminCheckInRecord[]>{
    const query=new URLSearchParams(); if(pnr.trim())query.set('pnr',pnr.trim()); if(flight.trim())query.set('flightNumber',flight.trim());
    return this.api.getPath(`admin/check-ins${query.size?'?'+query.toString():''}`);
  }
  manifest(flightId:number):Observable<AdminManifestRow[]>{return this.api.getPath(`admin/check-ins/manifest?flightId=${encodeURIComponent(flightId)}`);}
  updateGate(passId:number,boardingGate:string):Observable<BoardingPass>{return this.api.update('admin/check-ins',`${passId}/gate`,{boardingGate});}
}
