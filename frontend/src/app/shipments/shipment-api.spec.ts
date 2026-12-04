import { TestBed } from '@angular/core/testing';
import { ShipmentApi } from './shipment-api';

describe('ShipmentApi', () => {
  let service: ShipmentApi;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(ShipmentApi);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });
});
