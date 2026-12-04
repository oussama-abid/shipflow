import { Component, inject, signal } from '@angular/core';
import { MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatButtonModule } from '@angular/material/button';
import { NonNullableFormBuilder, Validators, ReactiveFormsModule } from '@angular/forms';
import { MatFormField, MatLabel } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { ShipmentApi } from '../shipment-api';
import { HttpErrorResponse } from '@angular/common/http';

@Component({
  imports: [
    MatDialogModule,
    MatButtonModule,
    MatFormField,
    MatLabel,
    ReactiveFormsModule,
    MatInputModule,
  ],
  selector: 'app-shipment-form',
  styleUrl: './shipment-form.scss',
  templateUrl: './shipment-form.html',
})
export class ShipmentForm {
  private fb = inject(NonNullableFormBuilder);
  private api = inject(ShipmentApi);
  private dialogRef = inject(MatDialogRef<ShipmentForm>);
  saving = signal(false);
  error = signal<string | null>(null);

  form = this.fb.group({
    sender: ['', [Validators.required, Validators.maxLength(255)]],
    recipient: ['', [Validators.required, Validators.maxLength(255)]],
    destinationAddress: ['', [Validators.required, Validators.maxLength(500)]],
  });

  submit() {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    this.saving.set(true);
    this.error.set(null);
    this.api.create(this.form.getRawValue()).subscribe({
      next: (shipment) => this.dialogRef.close(shipment),
      error: (response: HttpErrorResponse) => {
        this.saving.set(false);
        const fieldErrors = response.status === 400 ? response.error?.errors : null;
        if (fieldErrors) {
          for (const [field, message] of Object.entries(fieldErrors)) {
            this.form.get(field)?.setErrors({ server: message });
          }
        } else {
          this.error.set('Shipment could not be created. Try again.');
        }
      },
    });
  }
}
