import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { MatDialogRef } from '@angular/material/dialog';
import { vi } from 'vitest';
import { ShipmentForm } from './shipment-form';

describe('ShipmentForm', () => {
  let fixture: ComponentFixture<ShipmentForm>;
  let component: ShipmentForm;
  let http: HttpTestingController;
  const dialogRef = { close: vi.fn() };

  beforeEach(async () => {
    dialogRef.close.mockReset();
    await TestBed.configureTestingModule({
      imports: [ShipmentForm],
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        { provide: MatDialogRef, useValue: dialogRef },
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(ShipmentForm);
    component = fixture.componentInstance;
    http = TestBed.inject(HttpTestingController);
    await fixture.whenStable();
  });

  afterEach(() => http.verify());

  function fillValidForm() {
    component.form.setValue({
      sender: 'Alice',
      recipient: 'Bob',
      destinationAddress: 'Hauptstr. 1, Bremen',
    });
  }

  it('does not send an invalid form', () => {
    component.submit();

    http.expectNone((r) => r.url.endsWith('/shipments'));
    expect(component.form.controls.sender.touched).toBe(true);
  });

  it('sends the form and closes the dialog with the created shipment', () => {
    fillValidForm();
    component.submit();

    const request = http.expectOne((r) => r.method === 'POST' && r.url.endsWith('/shipments'));
    expect(request.request.body).toEqual({
      sender: 'Alice',
      recipient: 'Bob',
      destinationAddress: 'Hauptstr. 1, Bremen',
    });
    request.flush({ trackingNumber: 'SF-TEST0001' });

    expect(dialogRef.close).toHaveBeenCalledWith({ trackingNumber: 'SF-TEST0001' });
  });

  it('shows server validation errors at the matching field', async () => {
    fillValidForm();
    component.submit();

    http
      .expectOne((r) => r.url.endsWith('/shipments'))
      .flush(
        { title: 'Validation failed', errors: { sender: 'must not be blank' } },
        { status: 400, statusText: 'Bad Request' },
      );
    component.form.markAllAsTouched();
    await fixture.whenStable();

    expect(component.form.controls.sender.getError('server')).toBe('must not be blank');
    expect(fixture.nativeElement.textContent).toContain('must not be blank');
    expect(component.saving()).toBe(false);
    expect(dialogRef.close).not.toHaveBeenCalled();
  });

  it('shows a general message when the server fails', async () => {
    fillValidForm();
    component.submit();

    http
      .expectOne((r) => r.url.endsWith('/shipments'))
      .flush(null, { status: 500, statusText: 'Server Error' });
    await fixture.whenStable();

    expect(component.error()).toBe('Shipment could not be created. Try again.');
    expect(fixture.nativeElement.textContent).toContain('Shipment could not be created');
    expect(dialogRef.close).not.toHaveBeenCalled();
  });
});
