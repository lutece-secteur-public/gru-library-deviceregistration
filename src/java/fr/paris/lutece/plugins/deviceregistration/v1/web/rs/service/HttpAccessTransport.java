/*
 * Copyright (c) 2002-2026, City of Paris
 * All rights reserved.
 *
 * Redistribution and use in source and binary forms, with or without
 * modification, are permitted provided that the following conditions
 * are met:
 *
 *  1. Redistributions of source code must retain the above copyright notice
 *     and the following disclaimer.
 *
 *  2. Redistributions in binary form must reproduce the above copyright notice
 *     and the following disclaimer in the documentation and/or other materials
 *     provided with the distribution.
 *
 *  3. Neither the name of 'Mairie de Paris' nor 'Lutece' nor the names of its
 *     contributors may be used to endorse or promote products derived from
 *     this software without specific prior written permission.
 *
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS"
 * AND ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE
 * IMPLIED WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE
 * ARE DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT HOLDERS OR CONTRIBUTORS BE
 * LIABLE FOR ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR
 * CONSEQUENTIAL DAMAGES (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF
 * SUBSTITUTE GOODS OR SERVICES; LOSS OF USE, DATA, OR PROFITS; OR BUSINESS
 * INTERRUPTION) HOWEVER CAUSED AND ON ANY THEORY OF LIABILITY, WHETHER IN
 * CONTRACT, STRICT LIABILITY, OR TORT (INCLUDING NEGLIGENCE OR OTHERWISE)
 * ARISING IN ANY WAY OUT OF THE USE OF THIS SOFTWARE, EVEN IF ADVISED OF THE
 * POSSIBILITY OF SUCH DAMAGE.
 *
 * License 1.0
 */
package fr.paris.lutece.plugins.deviceregistration.v1.web.rs.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import fr.paris.lutece.plugins.deviceregistration.v1.web.exception.DeviceRegistrationException;
import fr.paris.lutece.plugins.deviceregistration.v1.web.rs.dto.ErrorResponse;
import fr.paris.lutece.plugins.deviceregistration.v1.web.rs.util.Constants;
import fr.paris.lutece.plugins.deviceregistration.v1.web.service.IHttpTransportProvider;
import fr.paris.lutece.util.httpaccess.HttpAccess;
import fr.paris.lutece.util.httpaccess.HttpAccessException;
import fr.paris.lutece.util.httpaccess.InvalidResponseStatus;
import org.apache.commons.lang3.StringUtils;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * IHttpTransportProvider which uses library-httpaccess
 */
public class HttpAccessTransport implements IHttpTransportProvider
{
    private static final String ERROR_CALL = "LibraryDeviceRegistration - Error HttpAccessTransport : ";
    private static final String ERROR_STATUS = "LibraryDeviceRegistration - The API returned the status ";
    private static final String MESSAGES_SEPARATOR = " : ";

    protected HttpAccess _httpClient;
    protected String _strEndPoint;

    /**
     * Constructor using the default HttpAccessService
     */
    public HttpAccessTransport( )
    {
        this( new HttpAccess( CustomResponseStatusValidator.getInstance( ) ) );
    }

    /**
     * Constructor with a given HttpAccess, which must reject the non 2xx statuses
     *
     * @param httpClient
     *            the HttpAccess to use
     */
    public HttpAccessTransport( final HttpAccess httpClient )
    {
        _httpClient = httpClient;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void doDeleteJSON( final String strUrl, final Map<String, String> mapHeadersRequest, final Object json,
            final ObjectMapper mapper ) throws DeviceRegistrationException
    {
        final Map<String, String> mapHeaders = new HashMap<>( mapHeadersRequest );
        mapHeaders.put( Constants.ACCEPT, Constants.APPLICATION_JSON );

        try
        {
            addAuthentication( mapHeaders );

            final String strJSON = ( json != null ) ? mapper.writeValueAsString( json ) : StringUtils.EMPTY;

            _httpClient.doDeleteJSON( strUrl, strJSON, null, null, mapHeaders, null );
        }
        catch( HttpAccessException | JsonProcessingException e )
        {
            final DeviceRegistrationException exception = buildException( e, mapper );
            onCallError( exception );
            throw exception;
        }
    }

    /**
     * Adds a specific authentication to the request. Default: no authentication.
     *
     * @param mapHeadersRequest
     *            the request headers
     * @throws DeviceRegistrationException
     *             if the authentication fails
     */
    protected void addAuthentication( final Map<String, String> mapHeadersRequest ) throws DeviceRegistrationException
    {
        // no authentication by default
    }

    /**
     * Called when a call to the API fails, before the exception is thrown. Default: nothing.
     *
     * @param e
     *            the error of the call
     */
    protected void onCallError( final DeviceRegistrationException e )
    {
        // nothing by default
    }

    /**
     * Builds the exception thrown for a failed call, with the HTTP status and the messages of the error response when there is one.
     *
     * @param e
     *            the root exception
     * @param mapper
     *            the mapper used to read the error response
     * @return the exception to throw
     */
    protected DeviceRegistrationException buildException( final Exception e, final ObjectMapper mapper )
    {
        if ( e instanceof InvalidResponseStatus )
        {
            final InvalidResponseStatus invalidStatus = (InvalidResponseStatus) e;
            final int nStatus = invalidStatus.getResponseStatus( );

            final String strBody = invalidStatus.getResponseBody( );

            final List<String> listMessages = readErrorMessages( strBody, mapper );
            final String strMessage = ( ( listMessages != null ) && !listMessages.isEmpty( ) )
                    ? ERROR_STATUS + nStatus + MESSAGES_SEPARATOR + String.join( ", ", listMessages )
                    : ERROR_STATUS + nStatus;

            return new DeviceRegistrationException( strMessage, nStatus, listMessages, strBody, e );
        }

        return new DeviceRegistrationException( ERROR_CALL + e.getMessage( ), e );
    }

    /**
     * Reads the messages of an error response body.
     *
     * @param strBody
     *            the response body
     * @param mapper
     *            the mapper
     * @return the messages, or null if the body is not an error response
     */
    private static List<String> readErrorMessages( final String strBody, final ObjectMapper mapper )
    {
        if ( StringUtils.isBlank( strBody ) )
        {
            return null;
        }

        try
        {
            return mapper.readValue( strBody, ErrorResponse.class ).getMessages( );
        }
        catch( JsonProcessingException e )
        {
            return null;
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void setApiEndPointUrl( final String strApiEndPointUrl )
    {
        _strEndPoint = strApiEndPointUrl;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String getApiEndPointUrl( )
    {
        return _strEndPoint;
    }
}
