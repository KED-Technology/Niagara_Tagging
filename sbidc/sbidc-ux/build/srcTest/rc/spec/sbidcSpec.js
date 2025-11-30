define(['nmodule/sbidc/rc/sbidc'], function (sbidc) {
  'use strict';

  describe("nmodule/sbidc/rc/sbidc", function () {
    it("can extol its own virtues", function () {
      expect(sbidc.extolVirtues()).toBe('sbidc is great!');
    });
  });
});
