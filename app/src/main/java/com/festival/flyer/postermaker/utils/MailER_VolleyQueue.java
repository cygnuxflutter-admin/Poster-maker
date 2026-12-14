package com.festival.flyer.postermaker.utils;

import android.content.Context;

import com.android.volley.RequestQueue;
import com.android.volley.toolbox.Volley;

/**
 * One app-wide Volley RequestQueue.
 *
 * The app used to call Volley.newRequestQueue(...) for almost every request. Each call starts a new cache
 * thread plus 4 network threads that are never stopped, and the queues created with an Activity context
 * kept that Activity alive. Volley is designed around a single long-lived queue.
 */
public final class MailER_VolleyQueue {

    private static volatile RequestQueue sQueue;

    private MailER_VolleyQueue() {}

    public static RequestQueue get(Context context) {
        RequestQueue q = sQueue;
        if (q == null) {
            synchronized (MailER_VolleyQueue.class) {
                q = sQueue;
                if (q == null) {
                    q = Volley.newRequestQueue(context.getApplicationContext());
                    sQueue = q;
                }
            }
        }
        return q;
    }
}
