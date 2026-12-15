import { describe, expect, it } from 'vitest';
import { render, screen } from '@testing-library/react';
import { SkillDots, TraitCompare } from '../components/viz';
import { ErrorState } from '../components/States';
import { ApiError } from '../api/client';

const traits = [{ code: 'UNDER_THE_HOOD', label: 'Making the hidden machinery work' }, { code: 'PEOPLE', label: 'Coordinating people and decisions' },
  { code: 'HARDWARE', label: 'Working close to physical hardware' }];

describe('TraitCompare', () => {
  it('shows traits the role relies on, with the student marker only when answers exist', () => {
    const { container, rerender } = render(<TraitCompare roleTraits={{ UNDER_THE_HOOD: 0.9, PEOPLE: 0.1, HARDWARE: 0 }} labels={traits} color="red" />);
    expect(screen.getByText('Making the hidden machinery work')).toBeInTheDocument();
    expect(screen.queryByText('Working close to physical hardware')).toBeNull();
    expect(container.querySelectorAll('.you')).toHaveLength(0);
    rerender(<TraitCompare roleTraits={{ UNDER_THE_HOOD: 0.9 }} studentTraits={{ UNDER_THE_HOOD: 0.4, HARDWARE: 0.8 }} labels={traits} color="red" />);
    expect(screen.getByText('Working close to physical hardware')).toBeInTheDocument();
    expect(container.querySelectorAll('.you')).toHaveLength(2);
    expect(screen.getByText('your answers')).toBeInTheDocument();
  });
});

describe('SkillDots', () => {
  it('draws have and need levels and says what is left', () => {
    const areas = [{ code: 'PROGRAMMING', label: 'Programming' }, { code: 'DSA', label: 'Data structures & algorithms' }];
    const { container } = render(<SkillDots targets={{ PROGRAMMING: 3, DSA: 1 }} skills={{ PROGRAMMING: 1, DSA: 2 }} labels={areas} />);
    expect(screen.getByText('2 levels to go')).toBeInTheDocument();
    expect(screen.getByText('met')).toBeInTheDocument();
    expect(container.querySelectorAll('.dot.have')).toHaveLength(3);
    expect(container.querySelectorAll('.dot.need')).toHaveLength(2);
  });
});

describe('ErrorState', () => {
  it('explains a network failure and offers a retry', () => {
    render(<ErrorState error={new ApiError(0, 'network', "Can't reach the Vector server.")} onRetry={() => {}} />);
    expect(screen.getByRole('alert')).toHaveTextContent('Can’t reach the server');
    expect(screen.getByRole('button', { name: 'Try again' })).toBeInTheDocument();
  });
  it('shows the API message and code for a validation error', () => {
    render(<ErrorState error={new ApiError(400, 'invalid_branch', 'Branch must be one of …')} />);
    expect(screen.getByRole('alert')).toHaveTextContent('Branch must be one of');
    expect(screen.getByText('Error code: invalid_branch')).toBeInTheDocument();
  });
});
