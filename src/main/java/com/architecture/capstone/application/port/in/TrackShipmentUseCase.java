package com.architecture.capstone.application.port.in;

import com.architecture.capstone.application.view.PublicTrackingView;

/** Inbound port for anonymous, public parcel tracking. */
public interface TrackShipmentUseCase {
    PublicTrackingView track(String trackingNumber);
}
