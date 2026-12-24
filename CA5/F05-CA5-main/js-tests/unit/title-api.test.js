const {
    fetchTitleDetails
} = require('../../src/main/resources/static/js/title-api.js');

describe('fetchTitleDetails', () => {

    test('calls the correct endpoint once and returns the response body', async () => {
        const title = {
            id: 'arrival',
            title: 'Arrival'
        };

        const json = jest.fn().mockResolvedValue(title);

        const mockFetch = jest.fn().mockResolvedValue({
            ok: true,
            status: 200,
            json
        });

        const result = await fetchTitleDetails('arrival', mockFetch);

        expect(mockFetch).toHaveBeenCalledTimes(1);

        expect(mockFetch).toHaveBeenCalledWith(
            '/api/titles/arrival',
            {
                headers: {
                    Accept: 'application/json'
                }
            }
        );

        expect(json).toHaveBeenCalledTimes(1);
        expect(result).toEqual(title);
    });

    test('URL-encodes the title id before making the request', async () => {
        const mockFetch = jest.fn().mockResolvedValue({
            ok: true,
            json: jest.fn().mockResolvedValue({})
        });

        await fetchTitleDetails('a/b ?#', mockFetch);

        expect(mockFetch).toHaveBeenCalledWith(
            '/api/titles/a%2Fb%20%3F%23',
            {
                headers: {
                    Accept: 'application/json'
                }
            }
        );

        expect(mockFetch).toHaveBeenCalledTimes(1);
    });

    test('throws a useful error when the title does not exist', async () => {
        const json = jest.fn();

        const mockFetch = jest.fn().mockResolvedValue({
            ok: false,
            status: 404,
            json
        });

        await expect(
            fetchTitleDetails('missing-title', mockFetch)
        ).rejects.toThrow('Title not found.');

        expect(mockFetch).toHaveBeenCalledTimes(1);
        expect(json).not.toHaveBeenCalled();
    });

    test.each([400, 500, 503])(
        'handles unsuccessful HTTP status %s',
        async (status) => {
            const mockFetch = jest.fn().mockResolvedValue({
                ok: false,
                status
            });

            await expect(
                fetchTitleDetails('arrival', mockFetch)
            ).rejects.toThrow('Could not load title details.');
        }
    );

    test('handles a network failure', async () => {
        const mockFetch = jest.fn().mockRejectedValue(
            new Error('Network failure')
        );

        await expect(
            fetchTitleDetails('arrival', mockFetch)
        ).rejects.toThrow('Network failure');
    });

    test.each([
        ['empty string', ''],
        ['null', null],
        ['undefined', undefined],
        ['number', 123],
        ['object', {}]
    ])('rejects an invalid title id: %s', async (label, id) => {
        const mockFetch = jest.fn();

        await expect(
            fetchTitleDetails(id, mockFetch)
        ).rejects.toThrow('A title id is required.');

        expect(mockFetch).not.toHaveBeenCalled();
    });
});