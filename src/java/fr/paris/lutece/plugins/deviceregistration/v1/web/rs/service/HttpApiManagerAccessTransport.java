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
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import fr.paris.lutece.plugins.deviceregistration.v1.web.exception.DeviceRegistrationException;
import fr.paris.lutece.plugins.deviceregistration.v1.web.rs.util.Constants;
import fr.paris.lutece.util.httpaccess.HttpAccess;
import fr.paris.lutece.util.httpaccess.HttpAccessException;
import fr.paris.lutece.util.httpaccess.InvalidResponseStatus;
import org.apache.commons.lang3.StringUtils;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

/**
 * IHttpTransportProvider which calls the API through an API Manager, with a client_credentials token kept until it expires or is rejected
 */
public final class HttpApiManagerAccessTransport extends HttpAccessTransport
{
    private static final String PARAMS_ACCESS_TOKEN = "access_token";
    private static final String PARAMS_VALIDITY = "expires_in";
    private static final String PARAMS_GRANT_TYPE = "grant_type";
    private static final String PARAMS_GRANT_TYPE_VALUE = "client_credentials";
    private static final String TYPE_AUTHENTIFICATION_BASIC = "Basic";
    private static final String TYPE_AUTHENTIFICATION_BEARER = "Bearer";
    private static final long TOKEN_REFRESH_MARGIN_SECONDS = 60;
    private static final String ERROR_NOT_CONFIGURED = "LibraryDeviceRegistration - The API Manager end point url and credentials are mandatory";
    private static final String ERROR_NO_TOKEN = "LibraryDeviceRegistration - No access token returned by the API Manager";
    private static final String ERROR_TOKEN_CALL = "LibraryDeviceRegistration - Error while getting the API Manager token : ";
    private static final String ERROR_TOKEN_STATUS = "the token end point returned the status ";

    private static final ObjectMapper _objectMapper = new ObjectMapper( );

    /** URL of the API Manager token end point */
    private String _strAccessManagerEndPointUrl;
    private String _strAccessManagerCredentials;

    private String _strToken;
    private Instant _expiration;

    /**
     * Constructor using the default HttpAccessService
     */
    public HttpApiManagerAccessTransport( )
    {
        super( );
    }

    /**
     * Constructor with a given HttpAccess, which must reject the non 2xx statuses
     *
     * @param httpClient
     *            the HttpAccess to use
     */
    public HttpApiManagerAccessTransport( final HttpAccess httpClient )
    {
        super( httpClient );
    }

    /**
     * @param strAccessManagerEndPointUrl
     *            the url of the API Manager token end point
     */
    public void setAccessManagerEndPointUrl( final String strAccessManagerEndPointUrl )
    {
        _strAccessManagerEndPointUrl = strAccessManagerEndPointUrl;
    }

    /**
     * @param strCredentials
     *            the API Manager credentials
     */
    public void setAccessManagerCredentials( final String strCredentials )
    {
        _strAccessManagerCredentials = strCredentials;
    }

    /**
     * Gets the API Manager token, refreshed when it expires within the minute.
     *
     * @return the token
     * @throws DeviceRegistrationException
     *             if the token cannot be retrieved
     */
    private synchronized String getToken( ) throws DeviceRegistrationException
    {
        if ( StringUtils.isEmpty( _strToken ) || ( _expiration == null )
                || Instant.now( ).isAfter( _expiration.minusSeconds( TOKEN_REFRESH_MARGIN_SECONDS ) ) )
        {
            refreshToken( );
        }

        return _strToken;
    }

    /**
     * Forgets the current token, so that the next call gets a new one.
     */
    private synchronized void invalidateToken( )
    {
        _strToken = null;
        _expiration = null;
    }

    /**
     * Gets a new token from the API Manager. The errors of the token end point are reported without HTTP status, so that they are never taken for an
     * answer of the Device Registration API.
     *
     * @throws DeviceRegistrationException
     *             if the token cannot be retrieved
     */
    private void refreshToken( ) throws DeviceRegistrationException
    {
        if ( StringUtils.isAnyBlank( _strAccessManagerEndPointUrl, _strAccessManagerCredentials ) )
        {
            throw new DeviceRegistrationException( ERROR_NOT_CONFIGURED );
        }

        final Map<String, String> mapHeadersRequest = new HashMap<>( );
        final Map<String, String> mapParams = new HashMap<>( );

        mapParams.put( PARAMS_GRANT_TYPE, PARAMS_GRANT_TYPE_VALUE );

        mapHeadersRequest.put( Constants.ACCEPT, Constants.APPLICATION_JSON );
        mapHeadersRequest.put( Constants.CONTENT_TYPE, Constants.APPLICATION_FORM_URLENCODED );
        mapHeadersRequest.put( Constants.AUTHORIZATION, TYPE_AUTHENTIFICATION_BASIC + " " + _strAccessManagerCredentials );

        try
        {
            final String strOutput = _httpClient.doPost( _strAccessManagerEndPointUrl, mapParams, null, null, mapHeadersRequest, new HashMap<>( ) );
            final JsonNode jsonNode = _objectMapper.readTree( strOutput );

            if ( ( jsonNode == null ) || !jsonNode.hasNonNull( PARAMS_ACCESS_TOKEN ) )
            {
                throw new DeviceRegistrationException( ERROR_NO_TOKEN );
            }

            _strToken = jsonNode.get( PARAMS_ACCESS_TOKEN ).textValue( );
            _expiration = Instant.now( ).plusSeconds( jsonNode.path( PARAMS_VALIDITY ).asLong( 0 ) );
        }
        catch( InvalidResponseStatus e )
        {
            throw new DeviceRegistrationException( ERROR_TOKEN_CALL + ERROR_TOKEN_STATUS + e.getResponseStatus( ), e );
        }
        catch( HttpAccessException | JsonProcessingException e )
        {
            throw new DeviceRegistrationException( ERROR_TOKEN_CALL + e.getMessage( ), e );
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected void addAuthentication( final Map<String, String> mapHeadersRequest ) throws DeviceRegistrationException
    {
        mapHeadersRequest.put( Constants.AUTHORIZATION, TYPE_AUTHENTIFICATION_BEARER + " " + getToken( ) );
    }

    /**
     * Forgets the token when the API rejects it (revoked or expired early), so that the next call gets a new one.
     *
     * @param e
     *            the error of the call
     */
    @Override
    protected void onCallError( final DeviceRegistrationException e )
    {
        if ( e.getHttpStatus( ) == Constants.HTTP_STATUS_UNAUTHORIZED )
        {
            invalidateToken( );
        }
    }
}
