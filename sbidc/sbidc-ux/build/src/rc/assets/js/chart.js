function _typeof(o) { "@babel/helpers - typeof"; return _typeof = "function" == typeof Symbol && "symbol" == typeof Symbol.iterator ? function (o) { return typeof o; } : function (o) { return o && "function" == typeof Symbol && o.constructor === Symbol && o !== Symbol.prototype ? "symbol" : typeof o; }, _typeof(o); }
function _classCallCheck(a, n) { if (!(a instanceof n)) throw new TypeError("Cannot call a class as a function"); }
function _defineProperties(e, r) { for (var t = 0; t < r.length; t++) { var o = r[t]; o.enumerable = o.enumerable || !1, o.configurable = !0, "value" in o && (o.writable = !0), Object.defineProperty(e, _toPropertyKey(o.key), o); } }
function _createClass(e, r, t) { return r && _defineProperties(e.prototype, r), t && _defineProperties(e, t), Object.defineProperty(e, "prototype", { writable: !1 }), e; }
function _toPropertyKey(t) { var i = _toPrimitive(t, "string"); return "symbol" == _typeof(i) ? i : i + ""; }
function _toPrimitive(t, r) { if ("object" != _typeof(t) || !t) return t; var e = t[Symbol.toPrimitive]; if (void 0 !== e) { var i = e.call(t, r || "default"); if ("object" != _typeof(i)) return i; throw new TypeError("@@toPrimitive must return a primitive value."); } return ("string" === r ? String : Number)(t); }
// Chart management and utilities
var ChartManager = /*#__PURE__*/function () {
  "use strict";

  function ChartManager() {
    _classCallCheck(this, ChartManager);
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
  return _createClass(ChartManager, [{
    key: "initTemperatureChart",
    value: function initTemperatureChart(canvasId) {
      var ctx = document.getElementById(canvasId).getContext('2d');

      // ES5 compatible object merging
      var options = Object.assign({}, this.defaultOptions);
      options.plugins = Object.assign({}, this.defaultOptions.plugins, {
        title: {
          display: true,
          text: 'Temperature Distribution',
          font: {
            size: 14
          }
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
  }, {
    key: "initPowerChart",
    value: function initPowerChart(canvasId) {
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
          font: {
            size: 14
          }
        }
      });
      var chart = new Chart(ctx, {
        type: 'bar',
        data: {
          labels: ['Source 1', 'Source 2'],
          datasets: [{
            label: 'Power Consumption (kW)',
            data: [65, 35],
            backgroundColor: ['rgba(52, 152, 219, 0.8)', 'rgba(46, 204, 113, 0.8)'],
            borderColor: ['rgba(52, 152, 219, 1)', 'rgba(46, 204, 113, 1)'],
            borderWidth: 1
          }]
        },
        options: options
      });
      this.charts.set(canvasId, chart);
      return chart;
    }
  }, {
    key: "updateTemperatureChart",
    value: function updateTemperatureChart(canvasId, data) {
      var chart = this.charts.get(canvasId);
      if (chart) {
        chart.data.datasets[0].data = data;
        chart.update();
      }
    }
  }, {
    key: "updatePowerChart",
    value: function updatePowerChart(canvasId, source1Data, source2Data) {
      var chart = this.charts.get(canvasId);
      if (chart) {
        chart.data.datasets[0].data = [source1Data, source2Data];
        chart.update();
      }
    }
  }, {
    key: "destroyChart",
    value: function destroyChart(canvasId) {
      var chart = this.charts.get(canvasId);
      if (chart) {
        chart.destroy();
        this.charts["delete"](canvasId);
      }
    }
  }, {
    key: "destroyAllCharts",
    value: function destroyAllCharts() {
      var _this = this;
      this.charts.forEach(function (chart, canvasId) {
        chart.destroy();
      });
      this.charts.clear();
    }
  }]);
}(); // Create global chart manager instance
var chartManager = new ChartManager();
