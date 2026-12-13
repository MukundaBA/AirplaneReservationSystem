import { ChangeDetectorRef, Component, afterNextRender, inject, Injector, OnInit, runInInjectionContext } from '@angular/core';
import { BookingCheckIn, BoardingPass, CheckInService } from '../../services/check-in.service';
import { updateViewWhenSettled } from '../../shared/async-view';

@Component({selector:'app-check-in',standalone:false,templateUrl:'./check-in.component.html',styleUrl:'./check-in.component.css'})
export class CheckInComponent implements OnInit {
  private readonly api=inject(CheckInService); private readonly cdr=inject(ChangeDetectorRef); private readonly injector=inject(Injector);
  bookings:BookingCheckIn[]=[]; selected:BookingCheckIn|null=null; selectedTicketIds=new Set<number>(); passes:BoardingPass[]=[];
  qrImages:Record<string,string>={}; loading=true; saving=false; error=''; notice='';
  ngOnInit():void{this.loadMine();}
  loadMine():void{
    this.loading=true; this.error='';
    updateViewWhenSettled(this.api.mine(),this.cdr,()=>this.loading=false).subscribe({
      next:rows=>{this.bookings=rows; if(this.selected){this.selected=rows.find(b=>b.bookingId===this.selected?.bookingId)??null; this.syncPasses();}},
      error:e=>this.error=this.message(e,'Your bookings could not be loaded.'),
    });
  }
  selectBooking(booking:BookingCheckIn):void{
    this.selected=booking; this.error=''; this.notice='';
    this.selectedTicketIds=new Set(booking.passengers.filter(p=>!p.checkedIn||!p.boardingPass).map(p=>p.ticketId)); this.syncPasses();
  }
  togglePassenger(ticketId:number):void{
    if(this.selectedTicketIds.has(ticketId))this.selectedTicketIds.delete(ticketId);else this.selectedTicketIds.add(ticketId);
  }
  checkInSelected():void{
    if(!this.selected||this.saving||!this.selected.eligible||!this.selectedTicketIds.size)return;
    this.saving=true;this.error='';this.notice='';
    updateViewWhenSettled(this.api.checkIn(this.selected.bookingId,[...this.selectedTicketIds]),this.cdr,()=>this.saving=false).subscribe({
      next:rows=>{this.passes=rows;this.selectedTicketIds.clear();this.notice=`Check-in complete for ${rows.length} passenger(s). Boarding pass(es) are ready.`;this.createQrImages(rows);this.loadMine();},
      error:e=>this.error=this.message(e,'Check-in could not be completed.'),
    });
  }
  showExistingPasses():void{this.syncPasses();}
  printPass(pass:BoardingPass):void{this.selectedPrintPass=pass;this.cdr.markForCheck();runInInjectionContext(this.injector,()=>afterNextRender(()=>window.print()));}
  selectedPrintPass:BoardingPass|null=null;
  private syncPasses():void{this.passes=this.selected?.passengers.flatMap(p=>p.boardingPass?[p.boardingPass]:[])??[];this.createQrImages(this.passes);}
  private createQrImages(passes:BoardingPass[]):void{
    for(const pass of passes)import('qrcode').then(({default:QRCode})=>QRCode.toDataURL(pass.boardingPassNumber,{errorCorrectionLevel:'M',margin:1,width:180}))
      .then(url=>{this.qrImages[pass.boardingPassNumber]=url;this.cdr.markForCheck();})
      .catch(()=>{this.error='A demonstration QR image could not be generated.';this.cdr.markForCheck();});
  }
  private message(error:any,fallback:string):string{return error?.error?.message||(error?.status===0?'Cannot reach the check-in service at http://localhost:8081.':`${fallback}${error?.status?` (HTTP ${error.status})`:''}`);}
}
