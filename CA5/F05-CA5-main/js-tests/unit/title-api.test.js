const { fetchTitleDetails } = require('../../src/main/resources/static/js/title-api.js');

describe('fetchTitleDetails', () => {
    test.todo('calls the title endpoint once and returns the response body');
    test.todo('URL-encodes the title id before making the request');
    test.todo('throws a useful error when the title does not exist');
    test.todo('rejects an empty title id without making a request');
});
