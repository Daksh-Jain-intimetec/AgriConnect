import { describe, expect, it } from 'vitest';
import { validateBooking } from '../pages/farmer/BookSlotPage.jsx';
import { validatePlan } from '../pages/manager/SlotPlannerPage.jsx';
import { validateInspection } from '../pages/officer/InspectionFormPage.jsx';

const problems = (errors) => Object.fromEntries(Object.entries(errors).filter(([, v]) => v));

describe('booking form checks', () => {
  const slot = { slotId: 4, remaining: 25 };

  it('needs a slot and a positive quantity within what is left', () => {
    expect(validateBooking(null, '5')).toEqual({ slotId: 'Choose a slot.' });
    expect(validateBooking(slot, '')).toEqual({ quantity: 'Quantity is required.' });
    expect(validateBooking(slot, '0')).toEqual({ quantity: 'Quantity must be greater than zero.' });
    expect(validateBooking(slot, '1.234')).toEqual({ quantity: 'Use at most two decimal places.' });
    expect(validateBooking(slot, '30')).toEqual({ quantity: 'Only 25 is left in this slot.' });
    expect(validateBooking(slot, '25')).toEqual({});
  });
});

describe('slot plan checks', () => {
  const plan = {
    from: '2026-12-22',
    to: '2026-12-28',
    weekdays: ['MONDAY'],
    windows: [{ start: '09:00', end: '11:00' }],
    capacity: '100',
  };

  it('accepts a sensible plan', () => {
    expect(problems(validatePlan(plan, '2026-12-21'))).toEqual({});
  });

  it('flags past dates, missing days, bad windows and capacity', () => {
    const bad = { ...plan, from: '2026-12-20', to: '2026-12-19', weekdays: [], windows: [{ start: '11:00', end: '09:00' }], capacity: '0' };
    expect(problems(validatePlan(bad, '2026-12-21'))).toEqual({
      from: 'Slots cannot start in the past.',
      to: 'To date cannot be before from date.',
      weekdays: 'Choose at least one weekday.',
      'windows[0].end': 'End time must be later than start time.',
      capacity: 'Capacity must be greater than zero.',
    });
  });
});

describe('inspection form checks', () => {
  const params = [{ name: 'moisture', label: 'Moisture', min: 0, max: 30 }];
  const base = { actualQuantity: '50', acceptedQuantity: '50', decision: 'ACCEPTED', remarks: '', observations: { moisture: '12' } };

  it('accepts a full acceptance', () => {
    expect(problems(validateInspection(base, params))).toEqual({});
  });

  it('ties accepted quantity to the decision and asks for remarks', () => {
    expect(problems(validateInspection({ ...base, decision: 'PARTIALLY_ACCEPTED' }, params))).toEqual({
      acceptedQuantity: 'For Partially accepted, accept more than zero but less than the actual quantity.',
      remarks: 'Give a reason when the produce is not fully accepted.',
    });
    expect(problems(validateInspection({ ...base, decision: 'REJECTED', remarks: 'Mould' }, params))).toEqual({
      acceptedQuantity: 'For Rejected, the accepted quantity must be zero.',
    });
  });

  it('checks observations against the configured range', () => {
    expect(problems(validateInspection({ ...base, observations: { moisture: '31' } }, params))).toEqual({
      'observations.moisture': 'Moisture must be at most 30.',
    });
    expect(problems(validateInspection({ ...base, observations: {} }, params))).toEqual({
      'observations.moisture': 'Moisture is required.',
    });
  });
});
