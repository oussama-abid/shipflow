import { ComponentFixture, TestBed } from '@angular/core/testing';
import { StatusBadge } from './status-badge';

describe('StatusBadge', () => {
  let fixture: ComponentFixture<StatusBadge>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [StatusBadge],
    }).compileComponents();

    fixture = TestBed.createComponent(StatusBadge);
  });

  it('shows a readable label and a class for the status', async () => {
    fixture.componentRef.setInput('status', 'OUT_FOR_DELIVERY');
    await fixture.whenStable();

    const badge = fixture.nativeElement.querySelector('span') as HTMLElement;
    expect(badge.textContent?.trim()).toBe('Out for delivery');
    expect(badge.classList).toContain('out_for_delivery');
  });
});
