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
package fr.paris.lutece.plugins.deviceregistration.v1.web.service;

import fr.paris.lutece.plugins.deviceregistration.v1.web.exception.DeviceRegistrationException;
import fr.paris.lutece.plugins.deviceregistration.v1.web.rs.service.MockHttpTransport;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit4.SpringJUnit4ClassRunner;

import javax.annotation.Resource;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

/**
 * Tests of DeviceRegistrationService, wired by Spring, with the HTTP layer mocked
 */
@RunWith( SpringJUnit4ClassRunner.class )
@ContextConfiguration( locations = {
        "classpath:test-deviceregistration.xml"
} )
public class DeviceRegistrationServiceTest
{
    private static final String CUSTOMER_ID = "3f9e2b1c-0000-4000-8000-000000000001";
    private static final String CONNECTION_ID = "guid-0001";
    private static final String PURGE_URL = "http://localhost:8080/site-moncompte/rest/deviceregistration/v1/token/purge";

    @Resource( name = "deviceregistration.deviceRegistrationService" )
    private DeviceRegistrationService _service;

    @Resource( name = "deviceregistration.httpTransport.mock" )
    private MockHttpTransport _httpTransport;

    @Before
    public void setUp( )
    {
        _httpTransport.reset( );
    }

    @Test
    public void testPurgeCustomerRegistrations( ) throws DeviceRegistrationException
    {
        assertTrue( _service.purgeCustomerRegistrations( CUSTOMER_ID, CONNECTION_ID ) );

        assertEquals( 1, _httpTransport.getCallCount( ) );
        assertEquals( "DELETE", _httpTransport.getLastMethod( ) );
        assertEquals( PURGE_URL, _httpTransport.getLastUrl( ) );
        assertFalse( _httpTransport.getLastHeaders( ).containsKey( "token_issuer" ) );
        assertEquals( "{\"customerId\":\"" + CUSTOMER_ID + "\",\"connectionId\":\"" + CONNECTION_ID + "\"}", _httpTransport.getLastBody( ) );
    }

    @Test
    public void testPurgeCustomerRegistrationsWithoutConnectionId( ) throws DeviceRegistrationException
    {
        assertTrue( _service.purgeCustomerRegistrations( CUSTOMER_ID, null ) );

        assertEquals( 1, _httpTransport.getCallCount( ) );
        assertEquals( "{\"customerId\":\"" + CUSTOMER_ID + "\"}", _httpTransport.getLastBody( ) );
    }

    @Test
    public void testPurgeNothingToDelete( ) throws DeviceRegistrationException
    {
        _httpTransport.setException( notFound( "{\"status\":\"NOT_FOUND\",\"messages\":[\"Nothing to delete\"]}" ) );

        assertFalse( _service.purgeCustomerRegistrations( CUSTOMER_ID, CONNECTION_ID ) );
    }

    @Test
    public void testPurgeServerError( )
    {
        _httpTransport.setException( new DeviceRegistrationException( "error", 500, null, null, null ) );

        try
        {
            _service.purgeCustomerRegistrations( CUSTOMER_ID, CONNECTION_ID );
            fail( "A 500 must be thrown" );
        }
        catch( DeviceRegistrationException e )
        {
            assertEquals( 500, e.getHttpStatus( ) );
        }
    }

    @Test
    public void testMandatoryParameters( )
    {
        assertRejected( ( ) -> _service.purgeCustomerRegistrations( " ", CONNECTION_ID ) );
        assertRejected( ( ) -> _service.purgeCustomerRegistrations( null, CONNECTION_ID ) );

        assertEquals( 0, _httpTransport.getCallCount( ) );
    }

    private static DeviceRegistrationException notFound( final String strBody )
    {
        return new DeviceRegistrationException( "not found", 404, null, strBody, null );
    }

    private static void assertRejected( final ServiceCall call )
    {
        try
        {
            call.run( );
            fail( "The call must be rejected" );
        }
        catch( DeviceRegistrationException e )
        {
            assertEquals( 0, e.getHttpStatus( ) );
        }
    }

    /**
     * Call of the service
     */
    @FunctionalInterface
    private interface ServiceCall
    {
        void run( ) throws DeviceRegistrationException;
    }
}
