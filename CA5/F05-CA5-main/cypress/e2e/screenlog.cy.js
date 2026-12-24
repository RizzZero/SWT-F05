describe('ScreenLog main user journey', () => {

    it('registers, logs in, searches, views details, and updates a watchlist item', () => {

        const email = `test-${Date.now()}@example.com`;
        const password = 'TestPassword123';

        // 1. Register a new user
        cy.visit('/register');

        cy.get('[data-cy="name-input"]')
            .type('Test User');

        cy.get('[data-cy="email-input"]')
            .type(email);

        cy.get('[data-cy="password-input"]')
            .type(password, { log: false });

        cy.get('[data-cy="register-submit"]').click();

        cy.location('pathname').should('match', /^\/catalog(?:;jsessionid=[^/;]+)?$/i);

        cy.get('[data-cy="logout-button"]')
            .should('be.visible');

        // 2. Log out and log back in
        cy.get('[data-cy="logout-button"]').click();

        cy.location('pathname').should('match', /^\/login(?:;jsessionid=[^/;]+)?$/i);

        cy.get('[data-cy="email-input"]').type(email);

        cy.get('[data-cy="password-input"]')
            .type(password, { log: false });

        cy.get('[data-cy="login-submit"]').click();

        cy.location('pathname').should('match', /^\/catalog(?:;jsessionid=[^/;]+)?$/i);

        cy.get('[data-cy="watchlist-link"]')
            .should('be.visible');

        // 3. Search for Arrival
        cy.get('[data-cy="search-input"]')
            .clear()
            .type('Arrival');

        cy.get('[data-cy="search-submit"]').click();

        cy.get('[data-cy="movie-card"][data-title-id="arrival"]')
            .should('be.visible')
            .and('contain.text', 'Arrival');

        // 4. Open Quick View and verify API response
        cy.intercept('GET', '/api/titles/arrival')
            .as('titleDetails');

        cy.get('[data-cy="movie-card"][data-title-id="arrival"]')
            .within(() => {
                cy.get('[data-cy="details-button"]').click();
            });

        cy.wait('@titleDetails').then(({ response }) => {
            expect(response.statusCode).to.equal(200);

            expect(response.body).to.include({
                id: 'arrival',
                title: 'Arrival'
            });

            cy.get('[data-cy="dialog-title"]')
                .should('be.visible')
                .and('have.text', response.body.title);
        });

        cy.get('[data-cy="dialog-close"]').click();

        // 5. Add Arrival to watchlist
        cy.get('[data-cy="movie-card"][data-title-id="arrival"]')
            .within(() => {
                cy.get('[data-cy="add-watchlist-button"]')
                    .click();
            });

        cy.get('[data-cy="watchlist-link"]').click();

        cy.location('pathname').should('match', /^\/watchlist(?:;jsessionid=[^/;]+)?$/i);

        cy.get('[data-cy="watchlist-item"][data-title-id="arrival"]')
            .should('be.visible')
            .and('contain.text', 'Arrival');

        // 6. Change watch status to COMPLETED
        cy.get('[data-cy="watchlist-item"][data-title-id="arrival"]')
            .within(() => {

                cy.get('[data-cy="status-select"]')
                    .select('COMPLETED');

                cy.get('[data-cy="save-status-button"]')
                    .click();
            });

        cy.get('[data-cy="watchlist-item"][data-title-id="arrival"]')
            .find('[data-cy="status-select"]')
            .should('have.value', 'COMPLETED');

        // Verify that the updated status persists after reload
        cy.reload();

        cy.get('[data-cy="watchlist-item"][data-title-id="arrival"]')
            .find('[data-cy="status-select"]')
            .should('have.value', 'COMPLETED');
    });
});