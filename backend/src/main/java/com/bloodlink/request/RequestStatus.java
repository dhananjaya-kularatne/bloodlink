package com.bloodlink.request;

/** Every request starts OPEN; the other states end it. */
public enum RequestStatus {

	OPEN, FULFILLED, CANCELLED, EXPIRED

}
