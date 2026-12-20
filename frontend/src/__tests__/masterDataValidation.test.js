import { describe, expect, it } from 'vitest';
import { validateCrop } from '../pages/admin/CropMasterPage.jsx';
import { validateRate } from '../pages/centre/RatesPanel.jsx';

const problems = (errors) => Object.fromEntries(Object.entries(errors).filter(([, v]) => v));

describe('crop form checks', () => {
  it('needs a code only for new crops and checks each parameter row', () => {
    const values = { code: '', name: 'Ragi', qualityParameters: [{ name: '', label: 'Moisture', min: '10', max: '5' }] };
    expect(problems(validateCrop(values, true))).toEqual({
      code: 'Crop code is required.',
      'qualityParameters[0].name': 'Parameter key is required.',
      'qualityParameters[0].max': 'Maximum must be greater than minimum.',
    });
    expect(problems(validateCrop({ ...values, qualityParameters: [] }, false))).toEqual({});
  });
});

describe('rate form checks', () => {
  it('rejects a non-positive rate, reversed dates and incomplete deductions', () => {
    const errors = problems(
      validateRate({
        ratePerUnit: '0',
        effectiveFrom: '2027-01-10',
        effectiveTo: '2027-01-01',
        deductions: [{ code: 'FEE', label: '', type: 'PERCENT', value: '' }],
      }),
    );
    expect(errors).toEqual({
      ratePerUnit: 'Rate per unit must be greater than zero.',
      effectiveTo: 'End date cannot be before the start date.',
      'deductions[0].label': 'Deduction label is required.',
      'deductions[0].value': 'Deduction value is required.',
    });
  });
});
