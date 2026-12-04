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

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import fr.paris.lutece.plugins.deviceregistration.v1.web.exception.DeviceRegistrationException;
import fr.paris.lutece.plugins.deviceregistration.v1.web.rs.dto.DeviceRegistrationDeleteRequest;
import fr.paris.lutece.util.httpaccess.HttpAccessException;
import fr.paris.lutece.util.httpaccess.InvalidResponseStatus;
import org.junit.Before;
import org.junit.Test;

import java.io.IOException;
import java.util.HashMap;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

/**
 * Tests of HttpApiManagerAccessTransport, without network
 */
public class HttpApiManagerAccessTransportTest
{
    private static final String URL = "http://localhost/api/deviceregistration/v1/token/purge";

    private ObjectMapper _mapper;
    private FakeHttpAccess _httpAccess;
    private HttpApiManagerAccessTransport _transport;

    @Before
    public void setUp( )
    {
        _mapper = new ObjectMapper( );
        _mapper.disable( DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES );
        _httpAccess = new FakeHttpAccess( );
        _transport = new HttpApiManagerAccessTransport( _httpAccess );
        _transport.setAccessManagerEndPointUrl( "http://localhost/api/token" );
        _transport.setAccessManagerCredentials( "Y3JlZGVudGlhbHM=" );
    }

    @Test
    public void testTokenKeptUntilExpiry( ) throws DeviceRegistrationException
    {
        _httpAccess.setTokenResponse( "{\"access_token\":\"abc\",\"expires_in\":3600}" );

        delete( );
        delete( );

        assertEquals( 1, _httpAccess.getTokenCallCount( ) );
        assertEquals( "Bearer abc", _httpAccess.getHeaders( ).get( 0 ).get( "Authorization" ) );
        assertEquals( "Bearer abc", _httpAccess.getHeaders( ).get( 1 ).get( "Authorization" ) );
    }

    @Test
    public void testExpiredTokenRefreshed( ) throws DeviceRegistrationException
    {
        _httpAccess.setTokenResponse( "{\"access_token\":\"abc\",\"expires_in\":0}" );

        delete( );
        delete( );

        assertEquals( 2, _httpAccess.getTokenCallCount( ) );
    }

    @Test
    public void testNoToken( )
    {
        _httpAccess.setTokenResponse( "{\"error\":\"invalid_client\"}" );

        try
        {
            delete( );
            fail( "The call must fail without token" );
        }
        catch( DeviceRegistrationException e )
        {
            assertEquals( 0, _httpAccess.getUrls( ).size( ) );
        }
    }

    @Test
    public void testTokenInvalidatedOnUnauthorized( ) throws DeviceRegistrationException
    {
        _httpAccess.setTokenResponse( "{\"access_token\":\"abc\",\"expires_in\":3600}" );
        _httpAccess.setException( new InvalidResponseStatus( "unauthorized", 401, "", null ) );

        try
        {
            delete( );
            fail( "A 401 must be thrown" );
        }
        catch( DeviceRegistrationException e )
        {
            assertEquals( 401, e.getHttpStatus( ) );
        }

        _httpAccess.setException( null );
        delete( );

        assertEquals( "The rejected token must be replaced", 2, _httpAccess.getTokenCallCount( ) );
    }

    @Test
    public void testTokenKeptOnOtherErrors( ) throws DeviceRegistrationException
    {
        _httpAccess.setTokenResponse( "{\"access_token\":\"abc\",\"expires_in\":3600}" );
        _httpAccess.setException( new InvalidResponseStatus( "error", 500, "", null ) );

        try
        {
            delete( );
            fail( "A 500 must be thrown" );
        }
        catch( DeviceRegistrationException e )
        {
            assertEquals( 500, e.getHttpStatus( ) );
        }

        _httpAccess.setException( null );
        delete( );

        assertEquals( 1, _httpAccess.getTokenCallCount( ) );
    }

    @Test
    public void testTokenEndPointErrorHasNoApiStatus( )
    {
        _httpAccess.setTokenException( new InvalidResponseStatus( "not found", 404, "{\"status\":\"NOT_FOUND\",\"messages\":[]}", null ) );

        try
        {
            delete( );
            fail( "The token error must be thrown" );
        }
        catch( DeviceRegistrationException e )
        {
            assertEquals( "A token error must never look like an answer of the API", 0, e.getHttpStatus( ) );
            assertTrue( e.getMessage( ).contains( "404" ) );
            assertEquals( 0, _httpAccess.getUrls( ).size( ) );
        }
    }

    @Test
    public void testTokenEndPointTechnicalError( )
    {
        _httpAccess.setTokenException( new HttpAccessException( "Connection refused", new IOException( "Connection refused" ) ) );

        try
        {
            delete( );
            fail( "The token error must be thrown" );
        }
        catch( DeviceRegistrationException e )
        {
            assertEquals( 0, e.getHttpStatus( ) );
            assertEquals( 0, _httpAccess.getUrls( ).size( ) );
        }
    }

    @Test
    public void testNotConfigured( )
    {
        _transport.setAccessManagerCredentials( null );

        try
        {
            delete( );
            fail( "The call must fail without credentials" );
        }
        catch( DeviceRegistrationException e )
        {
            assertEquals( "No token call without credentials", 0, _httpAccess.getTokenCallCount( ) );
            assertEquals( 0, _httpAccess.getUrls( ).size( ) );
        }
    }

    private void delete( ) throws DeviceRegistrationException
    {
        _transport.doDeleteJSON( URL, new HashMap<>( ), new DeviceRegistrationDeleteRequest( ), _mapper );
    }
}
