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
import fr.paris.lutece.plugins.deviceregistration.v1.web.exception.DeviceRegistrationException;
import fr.paris.lutece.plugins.deviceregistration.v1.web.rs.dto.DeviceRegistrationDeleteRequest;
import fr.paris.lutece.plugins.deviceregistration.v1.web.rs.util.Constants;
import fr.paris.lutece.plugins.deviceregistration.v1.web.service.IDeviceRegistrationTransportProvider;
import fr.paris.lutece.plugins.deviceregistration.v1.web.service.IHttpTransportProvider;
import org.apache.commons.lang3.StringUtils;

import java.util.HashMap;

/**
 * REST transport of the Device Registration API (v1)
 */
public class DeviceRegistrationTransportRest extends AbstractTransportRest implements IDeviceRegistrationTransportProvider
{
    private static final String FIELD_STATUS = "status";
    private static final String FIELD_MESSAGES = "messages";
    private static final String ERROR_MISSING_CUSTOMER_ID = "LibraryDeviceRegistration - A purge request must target one customer id";
    private static final String ERROR_NO_END_POINT = "LibraryDeviceRegistration - The url of the Device Registration API (apiEndPointUrl) "
            + "is not configured";
    private static final String SLASH = "/";

    /**
     * Constructor
     *
     * @param transportProvider
     *            the HTTP transport provider
     */
    public DeviceRegistrationTransportRest( final IHttpTransportProvider transportProvider )
    {
        super( transportProvider );
    }

    /**
     * {@inheritDoc} A 404 (nothing to delete) is not an error. The request is never sent without a customer id, and the connection id is
     * sent only when not blank.
     */
    @Override
    public boolean purgeCustomerRegistrations( final String strCustomerId, final String strConnectionId ) throws DeviceRegistrationException
    {
        if ( StringUtils.isBlank( strCustomerId ) )
        {
            throw new DeviceRegistrationException( ERROR_MISSING_CUSTOMER_ID );
        }

        final DeviceRegistrationDeleteRequest request = new DeviceRegistrationDeleteRequest( );
        request.setCustomerId( strCustomerId );
        if ( StringUtils.isNotBlank( strConnectionId ) )
        {
            request.setConnectionId( strConnectionId );
        }

        try
        {
            _httpTransport.doDeleteJSON( getPurgeUrl( ), new HashMap<>( ), request, _mapper );

            return true;
        }
        catch( DeviceRegistrationException e )
        {
            // the API answers 404 when there is nothing to delete
            if ( !isApiNotFound( e ) )
            {
                throw e;
            }

            return false;
        }
    }

    /**
     * Tells whether the exception is a 404 answered by the Device Registration API itself, and not by a proxy or a server that does not know the url:
     * the body must be the Lutece JSON envelope with the NOT_FOUND status and the messages field.
     *
     * @param e
     *            the exception
     * @return true if the API answered 404
     */
    private static boolean isApiNotFound( final DeviceRegistrationException e )
    {
        if ( ( e.getHttpStatus( ) != Constants.HTTP_STATUS_NOT_FOUND ) || StringUtils.isBlank( e.getResponseBody( ) ) )
        {
            return false;
        }

        try
        {
            final JsonNode node = _mapper.readTree( e.getResponseBody( ) );

            return ( node != null ) && node.isObject( ) && node.has( FIELD_MESSAGES )
                    && Constants.ENVELOPE_STATUS_NOT_FOUND.equals( node.path( FIELD_STATUS ).asText( null ) );
        }
        catch( JsonProcessingException jpe )
        {
            return false;
        }
    }

    /**
     * @return the url of the token resource, built from the current end point url without its trailing slash
     */
    private String getTokenUrl( ) throws DeviceRegistrationException
    {
        if ( StringUtils.isBlank( _httpTransport.getApiEndPointUrl( ) ) )
        {
            throw new DeviceRegistrationException( ERROR_NO_END_POINT );
        }

        String strEndPointUrl = _httpTransport.getApiEndPointUrl( );
        if ( strEndPointUrl.endsWith( SLASH ) )
        {
            strEndPointUrl = strEndPointUrl.substring( 0, strEndPointUrl.length( ) - SLASH.length( ) );
        }
        return strEndPointUrl + Constants.VERSION_PATH_V1 + Constants.TOKEN_PATH;
    }

    /**
     * @return the url of the purge resource, which deletes the registrations of a customer for every application
     */
    private String getPurgeUrl( ) throws DeviceRegistrationException
    {
        return getTokenUrl( ) + Constants.PURGE_PATH;
    }
}
