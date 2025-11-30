// Chart management and utilities
class ChartManager {
    constructor() {
        this.charts = new Map();
        this.defaultOptions = {
            responsive: true,
            maintainAspectRatio: false,
            plugins: {
                legend: {
                    position: 'bottom',
                    labels: {
                        padding: 20,
                        usePointStyle: true
                    }
                }
            }
        };
    }

    initTemperatureChart(canvasId) {
        var ctx = document.getElementById(canvasId).getContext('2d');

        // ES5 compatible object merging
        var options = Object.assign({}, this.defaultOptions);
        options.plugins = Object.assign({}, this.defaultOptions.plugins, {
            title: {
                display: true,
                text: 'Temperature Distribution',
                font: { size: 14 }
            }
        });

        var chart = new Chart(ctx, {
            type: 'doughnut',
            data: {
                labels: ['High', 'Medium', 'Low', 'Mid RH'],
                datasets: [{
                    data: [25, 35, 20, 20],
                    backgroundColor: ['#e74c3c', '#f39c12', '#27ae60', '#3498db'],
                    borderWidth: 2,
                    borderColor: '#fff'
                }]
            },
            options: options
        });

        this.charts.set(canvasId, chart);
        return chart;
    }

    initPowerChart(canvasId) {
        var ctx = document.getElementById(canvasId).getContext('2d');

        // ES5 compatible object merging
        var options = Object.assign({}, this.defaultOptions, {
            scales: {
                y: {
                    beginAtZero: true,
                    title: {
                        display: true,
                        text: 'Power (kW)'
                    }
                }
            }
        });

        options.plugins = Object.assign({}, this.defaultOptions.plugins, {
            title: {
                display: true,
                text: 'Power Source Distribution',
                font: { size: 14 }
            }
        });

        var chart = new Chart(ctx, {
            type: 'bar',
            data: {
                labels: ['Source 1', 'Source 2'],
                datasets: [{
                    label: 'Power Consumption (kW)',
                    data: [65, 35],
                    backgroundColor: [
                        'rgba(52, 152, 219, 0.8)',
                        'rgba(46, 204, 113, 0.8)'
                    ],
                    borderColor: [
                        'rgba(52, 152, 219, 1)',
                        'rgba(46, 204, 113, 1)'
                    ],
                    borderWidth: 1
                }]
            },
            options: options
        });

        this.charts.set(canvasId, chart);
        return chart;
    }

    updateTemperatureChart(canvasId, data) {
        var chart = this.charts.get(canvasId);
        if (chart) {
            chart.data.datasets[0].data = data;
            chart.update();
        }
    }

    updatePowerChart(canvasId, source1Data, source2Data) {
        var chart = this.charts.get(canvasId);
        if (chart) {
            chart.data.datasets[0].data = [source1Data, source2Data];
            chart.update();
        }
    }

    destroyChart(canvasId) {
        var chart = this.charts.get(canvasId);
        if (chart) {
            chart.destroy();
            this.charts.delete(canvasId);
        }
    }

    destroyAllCharts() {
        var _this = this;
        this.charts.forEach(function(chart, canvasId) {
            chart.destroy();
        });
        this.charts.clear();
    }
}

// Create global chart manager instance
var chartManager = new ChartManager();