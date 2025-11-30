/* jshint node: true *//* eslint-env node */

"use strict";

const loadTasksRelative = require('grunt-niagara/lib/loadTasksRelative');

const SRC_FILES = [
  'src/rc/**/*.js',
  'Gruntfile.js',
  '!**/*.built.js',
  '!**/*.built.min.js'
];
const TEST_FILES = [
  'srcTest/rc/**/*.js'
];
const JS_FILES = SRC_FILES.concat(TEST_FILES);
const ALL_FILES = JS_FILES.concat('src/rc/**/*.css');

module.exports = function runGrunt(grunt) {

  grunt.initConfig({
    pkg: grunt.file.readJSON('package.json'),

    jsdoc: {
      src: SRC_FILES.concat([ 'README.md' ])
    },
    eslint: {
      src: JS_FILES,
      options: {
        plugins: [ 'react' ]
      }
    },
    babel: {
      options: {
        presets: [ '@babel/preset-env' ],
        plugins: [ '@babel/plugin-transform-react-jsx' ]
      },
      coverage: {
        options: {
          plugins: [ '@babel/plugin-transform-react-jsx', 'istanbul' ]
        }
      }
    },
    watch: {
      src: ALL_FILES
    },
    karma: {},
   requirejs: {
       compile: {
           options: {
               baseUrl: 'src/rc',

               paths: {
                   "api-client": "assets/js/api-client"
               },

               name: 'sbidc',
               out: 'build/src/rc/sbidc.built.min.js',

               exclude: ['api-client'],
               stubModules: ['api-client']
           }
       }
   },
    niagara: {
      station: {
        stationName: 'sbidc',
        forceCopy: true,
        sourceStationFolder: './srcTest/rc/stations/sbidcUnitTest'
      }
    }
  });

  loadTasksRelative(grunt, 'grunt-niagara');
    loadTasksRelative(grunt, 'grunt-contrib-less');
          grunt.loadNpmTasks('grunt-requirejs');

            // Default task
          grunt.registerTask('default', ['requirejs']);
          grunt.registerTask('build', ['babel', 'requirejs']);
};
