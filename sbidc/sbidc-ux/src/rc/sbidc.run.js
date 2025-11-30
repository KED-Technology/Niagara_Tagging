
require([ 'baja!',
         'bajaux/events',
         'nmodule/sbidc/rc/sbidc',
         'jquery',
         'nmodule/sbidc/rc/SbidcWidget',
         'hbs!nmodule/sbidc/rc/template/sbidc' ], function (
         baja,
         events,
         sbidc,
         $,
         SbidcWidget,
         template) {

  'use strict';

  $("#template").html(template({
    virtues: sbidc.extolVirtues()
  }));

  var widget = new SbidcWidget(),
      comp = baja.$('baja:Component', {
        'transcendent': true,
        'remarkable': true,
        'sublime': true,
        'superb': true,
        'distinguished': true
      });

  var widgetDiv = $('#widget'),
      description = $('#description');

  widget.initialize(widgetDiv)
    .then(function () {

      widgetDiv.on(events.MODIFY_EVENT, function () {
        widget.read()
          .then(function (value) {
            description.text(value);
          })
          .catch(baja.error);
      });

      return widget.load(comp);
    })
    .catch(baja.error);
});

