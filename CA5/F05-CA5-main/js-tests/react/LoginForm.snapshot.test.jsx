import React from 'react';
import { render } from '@testing-library/react';
import LoginForm from '../../js/react/LoginForm';

test('matches the approved LoginForm snapshot', () => {
    const { asFragment } = render(
        <LoginForm onSubmit={jest.fn()} />
    );

    expect(asFragment()).toMatchSnapshot();
});