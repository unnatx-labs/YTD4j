package com.unnatxlabs.ytd4j.application.port.out;

import com.unnatxlabs.ytd4j.domain.model.AppSettings;
import com.unnatxlabs.ytd4j.domain.model.BinariesStatus;
import com.unnatxlabs.ytd4j.domain.model.BinaryDownloadProgress;
import com.unnatxlabs.ytd4j.domain.model.BinaryInfo;
import com.unnatxlabs.ytd4j.domain.model.BinaryTool;

import java.util.function.Consumer;

/**
 * Outbound port responsible for locating, verifying, downloading, and updating yt-dlp and ffmpeg.
 */
public interface BinaryManagerPort {

    BinariesStatus inspect(AppSettings settings);

    BinaryInfo installOrUpdate(BinaryTool tool, Consumer<BinaryDownloadProgress> progressCallback);
}
