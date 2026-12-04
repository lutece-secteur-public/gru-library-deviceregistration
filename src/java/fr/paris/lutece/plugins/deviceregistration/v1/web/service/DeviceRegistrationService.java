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
import org.apache.commons.lang3.StringUtils;

/**
 * Service to manage the device registrations (push notification tokens) of a customer
 */
public class DeviceRegistrationService
{
    private static final String ERROR_MISSING_CUSTOMER_ID = "The customer id is mandatory";
    private static final String ERROR_NO_TRANSPORT = "The transport provider of the device registration service is not configured";

    /** transport provider */
    protected IDeviceRegistrationTransportProvider _transportProvider;

    /**
     * Simple Constructor
     */
    public DeviceRegistrationService( )
    {
        super( );
    }

    /**
     * Constructor with the transport provider
     *
     * @param transportProvider
     *            the transport provider
     */
    public DeviceRegistrationService( final IDeviceRegistrationTransportProvider transportProvider )
    {
        super( );
        _transportProvider = transportProvider;
    }

    /**
     * @param transportProvider
     *            the transport provider
     */
    public void setTransportProvider( final IDeviceRegistrationTransportProvider transportProvider )
    {
        _transportProvider = transportProvider;
    }

    /**
     * Purges all the registration tokens (devices) registered with the customer id or the connection id of one identity, whatever the application
     * which registered them. The other identities are never touched. Meant for the purge of the deleted identities.
     *
     * @param strCustomerId
     *            the customer id, mandatory
     * @param strConnectionId
     *            the connection id, optional: when blank, only the customer id is used
     * @return true if devices were deleted, false if the identity had none
     * @throws DeviceRegistrationException
     *             if the customer id is missing or the call fails
     */
    public boolean purgeCustomerRegistrations( final String strCustomerId, final String strConnectionId ) throws DeviceRegistrationException
    {
        checkMandatory( strCustomerId, ERROR_MISSING_CUSTOMER_ID );
        if ( _transportProvider == null )
        {
            throw new DeviceRegistrationException( ERROR_NO_TRANSPORT );
        }

        return _transportProvider.purgeCustomerRegistrations( strCustomerId, strConnectionId );
    }

    /**
     * Throws an exception if the value is blank.
     *
     * @param strValue
     *            the value
     * @param strError
     *            the error message
     * @throws DeviceRegistrationException
     *             if the value is blank
     */
    private static void checkMandatory( final String strValue, final String strError ) throws DeviceRegistrationException
    {
        if ( StringUtils.isBlank( strValue ) )
        {
            throw new DeviceRegistrationException( strError );
        }
    }
}
