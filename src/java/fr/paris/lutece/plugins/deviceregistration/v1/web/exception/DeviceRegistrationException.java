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
package fr.paris.lutece.plugins.deviceregistration.v1.web.exception;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Exception thrown by the Device Registration library
 */
public class DeviceRegistrationException extends Exception
{
    private static final long serialVersionUID = 4626315781226914312L;

    /** HTTP status returned by the API, 0 when the error does not come from an HTTP response */
    private final int _nHttpStatus;
    private final List<String> _listErrorMessages;
    private final String _strResponseBody;

    /**
     * Constructor
     *
     * @param strMessage
     *            the error message
     */
    public DeviceRegistrationException( final String strMessage )
    {
        this( strMessage, null );
    }

    /**
     * Constructor
     *
     * @param strMessage
     *            the error message
     * @param cause
     *            the cause
     */
    public DeviceRegistrationException( final String strMessage, final Throwable cause )
    {
        this( strMessage, 0, null, null, cause );
    }

    /**
     * Constructor for an error response of the API
     *
     * @param strMessage
     *            the error message
     * @param nHttpStatus
     *            the HTTP status of the response
     * @param listErrorMessages
     *            the messages of the error response, may be null
     * @param strResponseBody
     *            the body of the response, may be null
     * @param cause
     *            the cause
     */
    public DeviceRegistrationException( final String strMessage, final int nHttpStatus, final List<String> listErrorMessages,
            final String strResponseBody, final Throwable cause )
    {
        super( strMessage, cause );
        _nHttpStatus = nHttpStatus;
        _listErrorMessages = ( listErrorMessages != null ) ? new ArrayList<>( listErrorMessages ) : new ArrayList<>( );
        _strResponseBody = strResponseBody;
    }

    /**
     * @return the HTTP status returned by the API, 0 when the error does not come from an HTTP response
     */
    public int getHttpStatus( )
    {
        return _nHttpStatus;
    }

    /**
     * @return the messages of the error response of the API
     */
    public List<String> getErrorMessages( )
    {
        return Collections.unmodifiableList( _listErrorMessages );
    }

    /**
     * @return the body of the response of the API, null when the error does not come from an HTTP response
     */
    public String getResponseBody( )
    {
        return _strResponseBody;
    }
}
