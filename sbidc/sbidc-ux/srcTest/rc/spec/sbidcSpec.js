define([ 'nmodule/sbidc/rc/sbidc' ], function (sbidc) {
  'use strict';

  describe("nmodule/sbidc/rc/sbidc", () => {
    it("can extol its own virtues", () => {
      expect(sbidc.extolVirtues()).toBe('sbidc is great!');
    });
  });
});
