// Main Dashboard Application
var DashboardApp = (function() {
    function DashboardApp() {
        this.apiClient = apiClient;
        this.chartManager = chartManager;
        this.currentData = [];
        this.filteredData = [];
        this.currentPage = 1;
        this.rowsPerPage = 10;
        this.filters = {};

        this.initializeApp();
    }

    DashboardApp.prototype.initializeApp = function() {
        this.bindEvents();
        this.initializeCharts();
        this.loadInitialData();
        this.updateFilterOptions();
    };

    DashboardApp.prototype.bindEvents = function() {
        var self = this;

        // Filter controls
        document.getElementById('applyFilters').addEventListener('click', function() {
            self.applyFilters();
        });
        document.getElementById('clearFilters').addEventListener('click', function() {
            self.clearFilters();
        });

        // Data controls
        document.getElementById('refreshData').addEventListener('click', function() {
            self.refreshData();
        });
        document.getElementById('addSampleData').addEventListener('click', function() {
            self.addSampleData();
        });
        document.getElementById('exportData').addEventListener('click', function() {
            self.exportData();
        });

        // Table controls
        document.getElementById('searchTable').addEventListener('input', function(e) {
            self.searchTable(e.target.value);
        });
        document.getElementById('rowsPerPage').addEventListener('change', function(e) {
            self.rowsPerPage = parseInt(e.target.value);
            self.renderDataTable();
        });

        document.getElementById('prevPage').addEventListener('click', function() {
            self.previousPage();
        });
        document.getElementById('nextPage').addEventListener('click', function() {
            self.nextPage();
        });

        // Filter change events
        document.getElementById('floorFilter').addEventListener('change', function() {
            self.updateDependentFilters();
        });
        document.getElementById('hallFilter').addEventListener('change', function() {
            self.updateDependentFilters();
        });
    };

    DashboardApp.prototype.initializeCharts = function() {
        this.chartManager.initTemperatureChart('tempChart');
        this.chartManager.initPowerChart('powerChart');
    };

    DashboardApp.prototype.loadInitialData = function() {
        var self = this;
        this.showLoading();

        this.apiClient.getDashboardData()
            .then(function(dashboardData) {
                if (dashboardData.success) {
                    self.currentData = dashboardData.data || [];
                    self.filteredData = self.currentData.slice(); // ES5 array copy
                    self.updateDashboard(dashboardData.dashboardData);
                    self.renderDataTable();
                    self.updateHeaderStats();
                    self.showNotification('Data loaded successfully', 'success');
                } else {
                    throw new Error(dashboardData.error || 'Failed to load data');
                }
            })
            .catch(function(error) {
                console.error('Error loading initial data:', error);
                self.showNotification('Error loading data: ' + error.message, 'error');
            })
            .finally(function() {
                self.hideLoading();
            });
    };

    DashboardApp.prototype.refreshData = function() {
        this.loadInitialData();
    };

    DashboardApp.prototype.addSampleData = function() {
        var self = this;
        this.showLoading();

        this.apiClient.generateSampleData(50)
            .then(function(result) {
                if (result.success) {
                    self.showNotification('Added ' + result.savedPoints.length + ' sample data points', 'success');
                    return self.loadInitialData(); // Refresh to show new data
                } else {
                    throw new Error(result.error || 'Failed to add sample data');
                }
            })
            .catch(function(error) {
                console.error('Error adding sample data:', error);
                self.showNotification('Error adding sample data: ' + error.message, 'error');
            })
            .finally(function() {
                self.hideLoading();
            });
    };

    DashboardApp.prototype.updateDashboard = function(dashboardData) {
        // Update temperature overview
        if (dashboardData.typeCounts) {
            document.getElementById('tempCount').textContent =
                (dashboardData.typeCounts.temperature || 0) + ' points';
            document.getElementById('powerCount').textContent =
                (dashboardData.typeCounts.power || 0) + ' points';
        }

        // Update temperature stats
        if (dashboardData.typeAverages) {
            var tempAvg = dashboardData.typeAverages.temperature;
            if (tempAvg) {
                document.getElementById('avgTemp').textContent =
                    tempAvg.toFixed(1) + '°C';
            }
        }

        // Update power stats
        if (dashboardData.typeSums) {
            var totalPower = dashboardData.typeSums.power;
            if (totalPower) {
                document.getElementById('totalPower').textContent =
                    totalPower.toFixed(0) + ' kW';
            }
        }

        // Update rack count
        var uniqueRacks = new Set();
        var self = this;
        this.currentData.forEach(function(item) {
            var rackId = item.tags && item.tags.rackId;
            if (rackId) uniqueRacks.add(rackId);
        });
        document.getElementById('rackCount').textContent = uniqueRacks.size + ' racks';

        // Update charts with sample data (replace with actual data calculations)
        this.updateChartsWithData();

        // Update racks grid
        this.updateRacksGrid();
    };

    DashboardApp.prototype.updateChartsWithData = function() {
        // Calculate actual data for charts from currentData
        var tempData = this.calculateTemperatureDistribution();
        var powerData = this.calculatePowerDistribution();

        this.chartManager.updateTemperatureChart('tempChart', tempData);
        this.chartManager.updatePowerChart('powerChart', powerData.source1, powerData.source2);
    };

    DashboardApp.prototype.calculateTemperatureDistribution = function() {
        var tempPoints = this.currentData.filter(function(item) {
            return item.dataType === 'temperature';
        });
        var levels = { high: 0, mid: 0, midrh: 0, low: 0 };

        var self = this;
        tempPoints.forEach(function(point) {
            var level = point.tags && point.tags.tempLevel;
            if (level && levels.hasOwnProperty(level)) {
                levels[level]++;
            }
        });

        return [levels.high, levels.mid, levels.low, levels.midrh];
    };

    DashboardApp.prototype.calculatePowerDistribution = function() {
        var powerPoints = this.currentData.filter(function(item) {
            return item.dataType === 'power';
        });
        var source1 = 0, source2 = 0;

        powerPoints.forEach(function(point) {
            var source = point.tags && point.tags.powerSource;
            var value = point.value || 0;

            if (source === 'source1') source1 += value;
            else if (source === 'source2') source2 += value;
        });

        return { source1: Math.round(source1), source2: Math.round(source2) };
    };

    DashboardApp.prototype.updateRacksGrid = function() {
        var racksGrid = document.getElementById('racksGrid');
        var rackData = this.aggregateRackData();

        racksGrid.innerHTML = '';

        Object.keys(rackData).forEach(function(rackId) {
            var data = rackData[rackId];
            var rackItem = document.createElement('div');
            rackItem.className = 'rack-item ' + data.status;
            rackItem.innerHTML =
                '<div class="rack-id">' + rackId + '</div>' +
                '<div class="rack-temp">' + data.maxTemp + '°C</div>' +
                '<div class="rack-power">' + data.totalPower + 'kW</div>';

            var self = this;
            rackItem.addEventListener('click', function() {
                self.filterByRack(rackId);
            }.bind(this));
            racksGrid.appendChild(rackItem);
        }.bind(this));
    };

    DashboardApp.prototype.aggregateRackData = function() {
        var rackData = {};
        var self = this;

        this.currentData.forEach(function(item) {
            var rackId = item.tags && item.tags.rackId;
            if (!rackId) return;

            if (!rackData[rackId]) {
                rackData[rackId] = {
                    temps: [],
                    power: 0,
                    status: 'normal'
                };
            }

            if (item.dataType === 'temperature' && item.value) {
                rackData[rackId].temps.push(item.value);
            } else if (item.dataType === 'power' && item.value) {
                rackData[rackId].power += item.value;
            }
        });

        // Calculate derived values and status
        Object.keys(rackData).forEach(function(rackId) {
            var data = rackData[rackId];

            // ES5 compatible Math.max with apply
            data.maxTemp = data.temps.length > 0 ?
                Math.max.apply(null, data.temps).toFixed(1) : '-';
            data.totalPower = data.power.toFixed(0);

            // Determine status based on temperature
            var avgTemp = data.temps.length > 0 ?
                data.temps.reduce(function(a, b) { return a + b; }) / data.temps.length : 0;
            if (avgTemp > 35) data.status = 'critical';
            else if (avgTemp > 25) data.status = 'warning';
            else data.status = 'normal';
        });

        return rackData;
    };

    DashboardApp.prototype.renderDataTable = function() {
        var tableBody = document.getElementById('dataTableBody');
        var pageInfo = document.getElementById('pageInfo');

        // Apply pagination
        var startIndex = (this.currentPage - 1) * this.rowsPerPage;
        var endIndex = startIndex + this.rowsPerPage;
        var pageData = this.filteredData.slice(startIndex, endIndex);

        tableBody.innerHTML = '';

        var self = this;
        pageData.forEach(function(item) {
            var row = document.createElement('tr');
            row.className = 'fade-in';
            row.innerHTML =
                '<td>' + item.pointName + '</td>' +
                '<td>' + item.value + '</td>' +
                '<td>' + (item.tags && item.tags.floor || '-') + '</td>' +
                '<td>' + (item.tags && item.tags.serverHall || '-') + '</td>' +
                '<td>' + (item.tags && item.tags.rackId || '-') + '</td>' +
                '<td>' + (item.dataType || '-') + '</td>' +
                '<td>' + new Date(item.timestamp).toLocaleString() + '</td>';
            tableBody.appendChild(row);
        });

        // Update pagination info
        var totalPages = Math.ceil(this.filteredData.length / this.rowsPerPage);
        pageInfo.textContent = 'Page ' + this.currentPage + ' of ' + totalPages;

        // Update button states
        document.getElementById('prevPage').disabled = this.currentPage === 1;
        document.getElementById('nextPage').disabled = this.currentPage === totalPages;
    };

    DashboardApp.prototype.applyFilters = function() {
        this.filters = {
            floor: document.getElementById('floorFilter').value,
            serverHall: document.getElementById('hallFilter').value,
            rackId: document.getElementById('rackFilter').value,
            pointType: document.getElementById('typeFilter').value
        };

        // Remove empty filters
        Object.keys(this.filters).forEach(function(key) {
            if (!this.filters[key]) delete this.filters[key];
        }.bind(this));

        this.filterData();
        this.currentPage = 1;
        this.renderDataTable();
        this.updateDashboardStats();
    };

    DashboardApp.prototype.filterData = function() {
        var self = this;
        this.filteredData = this.currentData.filter(function(item) {
            return Object.keys(self.filters).every(function(key) {
                var value = self.filters[key];
                if (key === 'pointType') {
                    return item.dataType === value;
                }
                return item.tags && item.tags[key] === value;
            });
        });
    };

    DashboardApp.prototype.clearFilters = function() {
        document.getElementById('floorFilter').value = '';
        document.getElementById('hallFilter').value = '';
        document.getElementById('rackFilter').value = '';
        document.getElementById('typeFilter').value = '';

        this.filters = {};
        this.filteredData = this.currentData.slice(); // ES5 array copy
        this.currentPage = 1;
        this.renderDataTable();
        this.updateDashboardStats();
    };

    DashboardApp.prototype.updateFilterOptions = function() {
        // This would be populated based on actual data
        // For now, we'll use static options or update from data
    };

    DashboardApp.prototype.updateDependentFilters = function() {
        // Update hall filter based on selected floor, etc.
    };

    DashboardApp.prototype.searchTable = function(query) {
        var searchTerm = query.toLowerCase();
        var self = this;
        this.filteredData = this.currentData.filter(function(item) {
            return item.pointName.toLowerCase().includes(searchTerm) ||
                (item.tags && item.tags.floor && item.tags.floor.toLowerCase().includes(searchTerm)) ||
                (item.tags && item.tags.serverHall && item.tags.serverHall.toLowerCase().includes(searchTerm)) ||
                (item.tags && item.tags.rackId && item.tags.rackId.toLowerCase().includes(searchTerm));
        });
        this.currentPage = 1;
        this.renderDataTable();
    };

    DashboardApp.prototype.previousPage = function() {
        if (this.currentPage > 1) {
            this.currentPage--;
            this.renderDataTable();
        }
    };

    DashboardApp.prototype.nextPage = function() {
        var totalPages = Math.ceil(this.filteredData.length / this.rowsPerPage);
        if (this.currentPage < totalPages) {
            this.currentPage++;
            this.renderDataTable();
        }
    };

    DashboardApp.prototype.filterByRack = function(rackId) {
        document.getElementById('rackFilter').value = rackId;
        this.applyFilters();
    };

    DashboardApp.prototype.updateHeaderStats = function() {
        document.getElementById('totalPoints').textContent = this.currentData.length;

        var uniqueRacks = new Set();
        var self = this;
        this.currentData.forEach(function(item) {
            if (item.tags && item.tags.rackId) uniqueRacks.add(item.tags.rackId);
        });
        document.getElementById('activeRacks').textContent = uniqueRacks.size;

        document.getElementById('lastUpdate').textContent = new Date().toLocaleTimeString();
    };

    DashboardApp.prototype.updateDashboardStats = function() {
        // Update dashboard statistics based on filtered data
        var dashboardData = this.calculateDashboardStats();
        this.updateDashboard(dashboardData);
    };

    DashboardApp.prototype.calculateDashboardStats = function() {
        var self = this;
        var tempCount = this.filteredData.filter(function(item) {
            return item.dataType === 'temperature';
        }).length;
        var powerCount = this.filteredData.filter(function(item) {
            return item.dataType === 'power';
        }).length;

        return {
            typeCounts: {
                temperature: tempCount,
                power: powerCount
            }
        };
    };

    DashboardApp.prototype.exportData = function() {
        var dataStr = JSON.stringify(this.filteredData, null, 2);
        var dataBlob = new Blob([dataStr], { type: 'application/json' });
        var url = URL.createObjectURL(dataBlob);
        var link = document.createElement('a');
        link.href = url;
        link.download = 'dashboard-data-' + new Date().toISOString().split('T')[0] + '.json';
        document.body.appendChild(link);
        link.click();
        document.body.removeChild(link);
        URL.revokeObjectURL(url);

        this.showNotification('Data exported successfully', 'success');
    };

    DashboardApp.prototype.showLoading = function() {
        document.getElementById('loadingOverlay').style.display = 'flex';
    };

    DashboardApp.prototype.hideLoading = function() {
        document.getElementById('loadingOverlay').style.display = 'none';
    };

    DashboardApp.prototype.showNotification = function(message, type) {
        if (!type) type = 'info';
        var container = document.getElementById('notificationContainer');
        var notification = document.createElement('div');
        notification.className = 'notification ' + type;
        notification.innerHTML =
            '<i class="fas fa-' + this.getNotificationIcon(type) + '"></i>' +
            '<span>' + message + '</span>';

        container.appendChild(notification);

        var self = this;
        // Auto-remove after 5 seconds
        setTimeout(function() {
            if (notification.parentNode) {
                notification.parentNode.removeChild(notification);
            }
        }, 5000);
    };

    DashboardApp.prototype.getNotificationIcon = function(type) {
        var icons = {
            success: 'check-circle',
            error: 'exclamation-circle',
            warning: 'exclamation-triangle',
            info: 'info-circle'
        };
        return icons[type] || 'info-circle';
    };

    return DashboardApp;
})();

// Initialize the dashboard when the DOM is loaded
document.addEventListener('DOMContentLoaded', function() {
    window.dashboardApp = new DashboardApp();
});