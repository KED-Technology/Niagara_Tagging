// API Client for communicating with the TagDataServlet (ES5 Compatible)
var ApiClient = (function() {
    function ApiClient(baseUrl) {
        this.baseUrl = baseUrl || '';
        this.defaultHeaders = {
            'Content-Type': 'application/json'
        };
    }

    ApiClient.prototype.request = function(endpoint, options) {
        if (!options) options = {};
        var url = this.baseUrl + endpoint;

        // ES5 compatible object merging
        var config = {
            headers: Object.assign({}, this.defaultHeaders, options.headers),
            method: options.method || 'GET'
        };

        // Copy other properties
        if (options.body) config.body = options.body;
        if (options.credentials) config.credentials = options.credentials;

        return fetch(url, config)
            .then(function(response) {
                if (!response.ok) {
                    throw new Error('HTTP error! status: ' + response.status);
                }
                return response.json();
            })
            .catch(function(error) {
                console.error('API request failed:', error);
                throw error;
            });
    };

    // Data operations
    ApiClient.prototype.saveData = function(pointName, value) {
        var data = {
            action: 'save',
            pointName: pointName,
            value: value
        };

        return this.request('/api/tagdata/', {
            method: 'POST',
            body: JSON.stringify(data)
        });
    };

    ApiClient.prototype.batchSave = function(points) {
        var data = {
            action: 'batchSave',
            points: points
        };

        return this.request('/api/tagdata/', {
            method: 'POST',
            body: JSON.stringify(data)
        });
    };

    ApiClient.prototype.getAllData = function(limit, offset) {
        if (limit === undefined) limit = 1000;
        if (offset === undefined) offset = 0;

        var params = new URLSearchParams();
        params.append('action', 'getData');
        params.append('limit', limit.toString());
        params.append('offset', offset.toString());

        return this.request('/api/tagdata/?' + params.toString());
    };

    ApiClient.prototype.getDataByPointName = function(pointName) {
        var params = new URLSearchParams();
        params.append('action', 'getData');
        params.append('pointName', pointName);

        return this.request('/api/tagdata/?' + params.toString());
    };

    ApiClient.prototype.getDataByTags = function(filters) {
        if (!filters) filters = {};

        var params = new URLSearchParams();
        params.append('action', 'getByTags');

        for (var key in filters) {
            if (filters.hasOwnProperty(key)) {
                params.append(key, filters[key]);
            }
        }

        return this.request('/api/tagdata/?' + params.toString());
    };

    ApiClient.prototype.getDashboardData = function() {
        var params = new URLSearchParams();
        params.append('action', 'getDashboardData');

        return this.request('/api/tagdata/?' + params.toString());
    };

    // Utility methods
    ApiClient.prototype.generateSampleData = function(count) {
        if (count === undefined) count = 50;

        var samplePoints = [];
        var floors = ['1', '2', '3'];
        var halls = ['A', 'B', 'C'];
        var racks = [];
        for (var i = 0; i < 20; i++) {
            racks.push('R' + String(i + 1).padStart(3, '0'));
        }
        var tempLevels = ['high', 'mid', 'midrh', 'low'];
        var powerSources = ['source1', 'source2'];
        var phases = ['phase1', 'phase3'];
        var powerTypes = ['rkw', 'bkw', 'ykw', 'kwh', 'totalKwh'];

        for (var i = 0; i < count; i++) {
            var floor = floors[Math.floor(Math.random() * floors.length)];
            var hall = halls[Math.floor(Math.random() * halls.length)];
            var rack = racks[Math.floor(Math.random() * racks.length)];

            if (Math.random() > 0.5) {
                // Temperature point
                var tempLevel = tempLevels[Math.floor(Math.random() * tempLevels.length)];
                var pointName = 'floor' + floor + '_hall' + hall + '_rack' + rack + '_temp_' + tempLevel;
                var value = Math.random() * 30 + 15;

                samplePoints.push({
                    pointName: pointName,
                    value: parseFloat(value.toFixed(1))
                });
            } else {
                // Power point
                var source = powerSources[Math.floor(Math.random() * powerSources.length)];
                var phase = phases[Math.floor(Math.random() * phases.length)];
                var type = powerTypes[Math.floor(Math.random() * powerTypes.length)];
                var pointName = 'floor' + floor + '_hall' + hall + '_rack' + rack + '_power_' + source + '_' + phase + '_' + type;
                var value = Math.random() * 100 + 10;

                samplePoints.push({
                    pointName: pointName,
                    value: parseFloat(value.toFixed(2))
                });
            }
        }

        return this.batchSave(samplePoints);
    };

    return ApiClient;
})();

// Create global API client instance
var apiClient = new ApiClient();