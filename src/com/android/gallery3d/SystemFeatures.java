/**
 * Copyright (c) Qualcomm Technologies, Inc. and/or its subsidiaries.
 * SPDX-License-Identifier: BSD-3-Clause-Clear
**/
package com.android.gallery3d;

import android.content.Context;


/* The purpose of this singleton class is to fetch system features when
   app starts. This should be done by Application or first Activity
   class. Then other classes use the data it has already initialised
   from Framework
 */
public class SystemFeatures {
    private static SystemFeatures _instance;

    private boolean mIsScreenRound = false;
    private SystemFeatures() {
    }

    public static SystemFeatures getInstance() {
        if (_instance == null) {
            _instance = new SystemFeatures();
        }
        return _instance;
    }

    public void init(Context context) {
        //TODO: What if a phone is made with circular display in future ?
        mIsScreenRound = context.getResources().getConfiguration().
                                                isScreenRound();
    }

    public boolean isWatchScreenRound() {
        return mIsScreenRound;
    }

}
