package com.ked.sbidc;

import javax.baja.naming.BOrd;
import javax.baja.web.js.BJsBuild;

public class BSbidcModuleJsBuild extends BJsBuild
{
    public static final BSbidcModuleJsBuild INSTANCE = new BSbidcModuleJsBuild(
            "sbidc", //webdev ID
            new BOrd[] {
                    BOrd.make("module://sbidc/rc/sbidc.built.min.js")
            }
    );

    protected BSbidcModuleJsBuild(String id, BOrd[] builtFiles) {
        super(id, builtFiles);
    }

    //TYPE and private constructor
}
