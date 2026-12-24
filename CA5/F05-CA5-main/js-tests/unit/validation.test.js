const {
    isValidEmail,
    validateRegistration
} = require('../../src/main/resources/static/js/validation.js');

describe('registration validation', () => {

    const validForm = {
        displayName: 'Test User',
        email: 'user@example.com',
        password: '12345678'
    };

    test.each([
        'user@example.com',
        'user.name@example.org',
        ' user@example.com '
    ])('accepts valid email: %s', (email) => {
        expect(isValidEmail(email)).toBe(true);
    });

    test.each([
        'invalid-email',
        'user@',
        '@example.com',
        'user@example',
        '',
        '   ',
        null,
        123
    ])('rejects invalid email: %s', (email) => {
        expect(isValidEmail(email)).toBe(false);
    });

    test('accepts a complete valid registration form', () => {
        expect(validateRegistration(validForm)).toEqual({
            isValid: true,
            errors: []
        });
    });

    test.each(['', '   '])(
        'rejects an empty or blank display name: %s',
        (displayName) => {
            expect(validateRegistration({
                ...validForm,
                displayName
            })).toEqual({
                isValid: false,
                errors: ['Please enter your name.']
            });
        }
    );

    test('rejects an invalid email', () => {
        expect(validateRegistration({
            ...validForm,
            email: 'invalid'
        })).toEqual({
            isValid: false,
            errors: ['Please enter a valid email address.']
        });
    });

    test('rejects a password shorter than 8 characters', () => {
        expect(validateRegistration({
            ...validForm,
            password: '1234567'
        })).toEqual({
            isValid: false,
            errors: ['Password must contain at least 8 characters.']
        });
    });

    test('reports all invalid registration fields', () => {
        expect(validateRegistration({
            displayName: '',
            email: 'invalid',
            password: '123'
        })).toEqual({
            isValid: false,
            errors: [
                'Please enter your name.',
                'Please enter a valid email address.',
                'Password must contain at least 8 characters.'
            ]
        });
    });

    test.each([
        ['empty object', {}],
        ['null', null],
        ['undefined', undefined]
    ])('handles %s', (label, form) => {
        expect(validateRegistration(form)).toEqual({
            isValid: false,
            errors: [
                'Please enter your name.',
                'Please enter a valid email address.',
                'Password must contain at least 8 characters.'
            ]
        });
    });

    test('handles an incomplete registration object', () => {
        expect(validateRegistration({
            displayName: 'Test User'
        })).toEqual({
            isValid: false,
            errors: [
                'Please enter a valid email address.',
                'Password must contain at least 8 characters.'
            ]
        });
    });
});