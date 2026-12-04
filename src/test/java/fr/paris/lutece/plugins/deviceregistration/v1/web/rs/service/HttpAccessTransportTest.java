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
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

/**
 * Tests of HttpAccessTransport, without network
 */
public class HttpAccessTransportTest
{
    private static final String URL = "http://localhost/rest/deviceregistration/v1/token/purge";

    private ObjectMapper _mapper;
    private FakeHttpAccess _httpAccess;
    private HttpAccessTransport _transport;

    @Before
    public void setUp( )
    {
        _mapper = new ObjectMapper( );
        _mapper.disable( DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES );
        _httpAccess = new FakeHttpAccess( );
        _transport = new HttpAccessTransport( _httpAccess );
    }

    @Test
    public void testDoDeleteJSON( ) throws DeviceRegistrationException
    {
        final DeviceRegistrationDeleteRequest request = new DeviceRegistrationDeleteRequest( );
        request.setCustomerId( "cuid" );

        final Map<String, String> mapHeaders = new HashMap<>( );
        _transport.doDeleteJSON( URL, mapHeaders, request, _mapper );

        assertEquals( URL, _httpAccess.getUrls( ).get( 0 ) );
        assertEquals( "{\"customerId\":\"cuid\"}", _httpAccess.getLastBody( ) );
        assertEquals( "application/json", _httpAccess.getHeaders( ).get( 0 ).get( "Accept" ) );
        assertFalse( "The caller headers must not be modified", mapHeaders.containsKey( "Accept" ) );
    }

    @Test
    public void testErrorResponse( )
    {
        final String strBody = "{\"status\":\"BAD_REQUEST\",\"messages\":[\"Missing customer id\"]}";
        _httpAccess.setException( new InvalidResponseStatus( "error", 400, strBody, null ) );

        try
        {
            _transport.doDeleteJSON( URL, new HashMap<>( ), new DeviceRegistrationDeleteRequest( ), _mapper );
            fail( "A 400 must be thrown" );
        }
        catch( DeviceRegistrationException e )
        {
            assertEquals( 400, e.getHttpStatus( ) );
            assertEquals( Arrays.asList( "Missing customer id" ), e.getErrorMessages( ) );
            assertEquals( strBody, e.getResponseBody( ) );
        }
    }

    @Test
    public void testNonJsonErrorResponse( )
    {
        _httpAccess.setException( new InvalidResponseStatus( "error", 404, "<html>Not Found</html>", null ) );

        try
        {
            _transport.doDeleteJSON( URL, new HashMap<>( ), new DeviceRegistrationDeleteRequest( ), _mapper );
            fail( "A 404 must be thrown" );
        }
        catch( DeviceRegistrationException e )
        {
            assertEquals( 404, e.getHttpStatus( ) );
            assertTrue( e.getErrorMessages( ).isEmpty( ) );
        }
    }

    @Test
    public void testTechnicalError( )
    {
        _httpAccess.setException( new HttpAccessException( "Connection refused", new IOException( "Connection refused" ) ) );

        try
        {
            _transport.doDeleteJSON( URL, new HashMap<>( ), new DeviceRegistrationDeleteRequest( ), _mapper );
            fail( "The error must be thrown" );
        }
        catch( DeviceRegistrationException e )
        {
            assertEquals( 0, e.getHttpStatus( ) );
            assertTrue( e.getCause( ) instanceof HttpAccessException );
        }
    }

    @Test
    public void testStatusValidator( )
    {
        final CustomResponseStatusValidator validator = CustomResponseStatusValidator.getInstance( );

        assertTrue( validator.validate( 200 ) );
        assertTrue( validator.validate( 204 ) );
        assertFalse( validator.validate( 301 ) );
        assertFalse( validator.validate( 400 ) );
        assertFalse( validator.validate( 404 ) );
        assertFalse( validator.validate( 500 ) );
    }
}
