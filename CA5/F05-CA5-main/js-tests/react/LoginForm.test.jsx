import React from 'react';
import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import LoginForm from '../../js/react/LoginForm';

describe('LoginForm component', () => {

    test('renders email, password and submit controls', () => {
        render(<LoginForm onSubmit={jest.fn()} />);

        expect(screen.getByLabelText('Email')).toBeTruthy();
        expect(screen.getByLabelText('Password')).toBeTruthy();

        expect(screen.getByRole('button', {
            name: 'Log in'
        })).toBeTruthy();
    });

    test('updates input values when the user types', async () => {
        const user = userEvent.setup();

        render(<LoginForm onSubmit={jest.fn()} />);

        const email = screen.getByLabelText('Email');
        const password = screen.getByLabelText('Password');

        await user.type(email, 'user@example.com');
        await user.type(password, 'password123');

        expect(email.value).toBe('user@example.com');
        expect(password.value).toBe('password123');
    });

    test('submits the correct credentials through onSubmit', async () => {
        const user = userEvent.setup();
        const onSubmit = jest.fn();

        render(<LoginForm onSubmit={onSubmit} />);

        await user.type(
            screen.getByLabelText('Email'),
            'user@example.com'
        );

        await user.type(
            screen.getByLabelText('Password'),
            'password123'
        );

        await user.click(screen.getByRole('button', {
            name: 'Log in'
        }));

        expect(onSubmit).toHaveBeenCalledTimes(1);

        expect(onSubmit).toHaveBeenCalledWith({
            email: 'user@example.com',
            password: 'password123'
        });
    });

    test.each([
        ['both fields empty', '', ''],
        ['email empty', '', 'password123'],
        ['password empty', 'user@example.com', '']
    ])('does not submit when %s', async (label, email, password) => {
        const user = userEvent.setup();
        const onSubmit = jest.fn();

        render(<LoginForm onSubmit={onSubmit} />);

        if (email) {
            await user.type(
                screen.getByLabelText('Email'), email
            );
        }

        if (password) {
            await user.type(
                screen.getByLabelText('Password'), password
            );
        }

        await user.click(screen.getByRole('button', {
            name: 'Log in'
        }));

        expect(onSubmit).not.toHaveBeenCalled();
    });
});