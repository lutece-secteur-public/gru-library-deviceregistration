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

import fr.paris.lutece.plugins.deviceregistration.v1.web.exception.DeviceRegistrationException;
import fr.paris.lutece.util.httpaccess.InvalidResponseStatus;
import org.junit.Before;
import org.junit.Test;

import java.util.Arrays;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

/**
 * Tests of DeviceRegistrationTransportRest over the real HttpAccessTransport, the network being replaced by FakeHttpAccess: the errors go through
 * library-httpaccess as in production
 */
public class DeviceRegistrationTransportRestTest
{
    private static final String END_POINT = "http://localhost/rest/deviceregistration";
    private static final String PURGE_URL = END_POINT + "/v1/token/purge";
    private static final String CUSTOMER_ID = "3f9e2b1c-0000-4000-8000-000000000001";
    private static final String CONNECTION_ID = "guid-0001";

    private FakeHttpAccess _httpAccess;
    private HttpAccessTransport _httpTransport;
    private DeviceRegistrationTransportRest _transport;

    @Before
    public void setUp( )
    {
        _httpAccess = new FakeHttpAccess( );
        _httpTransport = new HttpAccessTransport( _httpAccess );
        _httpTransport.setApiEndPointUrl( END_POINT );
        _transport = new DeviceRegistrationTransportRest( _httpTransport );
    }

    @Test
    public void testPurgeAllApplications( ) throws DeviceRegistrationException
    {
        assertTrue( _transport.purgeCustomerRegistrations( CUSTOMER_ID, CONNECTION_ID ) );

        assertEquals( PURGE_URL, _httpAccess.getUrls( ).get( 0 ) );
        assertEquals( "{\"customerId\":\"" + CUSTOMER_ID + "\",\"connectionId\":\"" + CONNECTION_ID + "\"}", _httpAccess.getLastBody( ) );
        assertFalse( "The purge must not be limited to one application", _httpAccess.getHeaders( ).get( 0 ).containsKey( "token_issuer" ) );
    }

    @Test
    public void testPurgeWithoutConnectionId( ) throws DeviceRegistrationException
    {
        for ( final String strConnectionId : Arrays.asList( null, "", " " ) )
        {
            assertTrue( _transport.purgeCustomerRegistrations( CUSTOMER_ID, strConnectionId ) );

            assertEquals( "A blank connection id must not be sent", "{\"customerId\":\"" + CUSTOMER_ID + "\"}", _httpAccess.getLastBody( ) );
        }
    }

    @Test
    public void testPurgeNothingToDelete( ) throws DeviceRegistrationException
    {
        _httpAccess.setException( notFound( "{\"status\":\"NOT_FOUND\",\"messages\":[\"Nothing to delete\"]}" ) );

        assertFalse( _transport.purgeCustomerRegistrations( CUSTOMER_ID, CONNECTION_ID ) );
    }

    @Test
    public void testPurgeUnknownUrl( )
    {
        _httpAccess.setException( notFound( "<html><body>Not Found</body></html>" ) );

        try
        {
            _transport.purgeCustomerRegistrations( CUSTOMER_ID, CONNECTION_ID );
            fail( "A 404 of a server without the purge end point must be thrown" );
        }
        catch( DeviceRegistrationException e )
        {
            assertEquals( 404, e.getHttpStatus( ) );
        }
    }

    @Test
    public void testPurgeNeverSentWithoutCustomer( )
    {
        for ( final String strCustomerId : Arrays.asList( null, "", " " ) )
        {
            try
            {
                _transport.purgeCustomerRegistrations( strCustomerId, CONNECTION_ID );
                fail( "A purge without customer id must be refused" );
            }
            catch( DeviceRegistrationException e )
            {
                assertEquals( 0, e.getHttpStatus( ) );
            }
        }

        assertEquals( "No request must be sent", 0, _httpAccess.getUrls( ).size( ) );
    }

    @Test
    public void testEndPointWithTrailingSlash( ) throws DeviceRegistrationException
    {
        _httpTransport.setApiEndPointUrl( END_POINT + "/" );

        _transport.purgeCustomerRegistrations( CUSTOMER_ID, CONNECTION_ID );

        assertEquals( PURGE_URL, _httpAccess.getUrls( ).get( 0 ) );
    }

    @Test
    public void testServerMessagesInExceptionMessage( )
    {
        _httpAccess.setException(
                new InvalidResponseStatus( "error", 400, "{\"status\":\"BAD_REQUEST\",\"messages\":[\"Missing customer id\"]}", null ) );

        try
        {
            _transport.purgeCustomerRegistrations( CUSTOMER_ID, CONNECTION_ID );
            fail( "A 400 must be thrown" );
        }
        catch( DeviceRegistrationException e )
        {
            assertEquals( 400, e.getHttpStatus( ) );
            assertTrue( e.getMessage( ), e.getMessage( ).contains( "Missing customer id" ) );
        }
    }

    private static InvalidResponseStatus notFound( final String strBody )
    {
        return new InvalidResponseStatus( "not found", 404, strBody, null );
    }
}
