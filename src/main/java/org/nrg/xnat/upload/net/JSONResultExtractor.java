/*
 * upload-assistant: org.nrg.xnat.upload.net.JSONResultExtractor
 * XNAT http://www.xnat.org
 * Copyright (c) 2016, Washington University School of Medicine
 * All Rights Reserved
 *
 * Released under the Simplified BSD.
 */
package org.nrg.xnat.upload.net;

import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;

import org.json.JSONArray;
import org.json.JSONException;
import org.nrg.xnat.upload.net.RestServer.JSONDecoder;

class JSONResultExtractor implements HttpURLConnectionProcessor {
	private final JSONDecoder decoder;

	JSONResultExtractor(final JSONDecoder decoder) {
		this.decoder = decoder;
	}

	/*
	 * (non-Javadoc)
	 * @see HttpURLConnectionProcessor#prepare(java.net.HttpURLConnection)
	 */
	public void prepare(final HttpURLConnection connection) {}
	
	/*
	 * (non-Javadoc)
	 * @see HttpURLConnectionProcessor#process(java.net.HttpURLConnection)
	 */
	public void process(final HttpURLConnection connection) throws IOException, JSONException {
		final InputStream in = connection.getInputStream();
		try {
			final JSONArray entries = RestServer.extractResultFromEntity(RestServer.extractJSONEntity(in));
			for (int i = 0; i < entries.length(); i++) {
				decoder.decode(entries.getJSONObject(i));
			}
		} finally {
			in.close();
		}
	}
}
