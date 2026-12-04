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
import fr.paris.lutece.plugins.deviceregistration.v1.web.service.IHttpTransportProvider;

import java.util.HashMap;
import java.util.Map;

/**
 * IHttpTransportProvider for the tests: records the last request and throws a scripted exception
 */
public class MockHttpTransport implements IHttpTransportProvider
{
    private String _strEndPoint;
    private DeviceRegistrationException _exception;

    private int _nCallCount;
    private String _strLastMethod;
    private String _strLastUrl;
    private Map<String, String> _mapLastHeaders;
    private String _strLastBody;

    /**
     * Resets the recorded request and the scripted response
     */
    public void reset( )
    {
        _exception = null;
        _nCallCount = 0;
        _strLastMethod = null;
        _strLastUrl = null;
        _mapLastHeaders = null;
        _strLastBody = null;
    }

    /**
     * @param exception
     *            the exception thrown by the next calls
     */
    public void setException( final DeviceRegistrationException exception )
    {
        _exception = exception;
    }

    @Override
    public void doDeleteJSON( final String strUrl, final Map<String, String> mapHeadersRequest, final Object json,
            final ObjectMapper mapper ) throws DeviceRegistrationException
    {
        try
        {
            record( "DELETE", strUrl, mapHeadersRequest, mapper.writeValueAsString( json ) );
        }
        catch( JsonProcessingException e )
        {
            throw new DeviceRegistrationException( e.getMessage( ), e );
        }
    }

    private void record( final String strMethod, final String strUrl, final Map<String, String> mapHeaders, final String strBody )
            throws DeviceRegistrationException
    {
        _nCallCount++;
        _strLastMethod = strMethod;
        _strLastUrl = strUrl;
        _mapLastHeaders = new HashMap<>( mapHeaders );
        _strLastBody = strBody;

        if ( _exception != null )
        {
            throw _exception;
        }
    }

    @Override
    public String getApiEndPointUrl( )
    {
        return _strEndPoint;
    }

    @Override
    public void setApiEndPointUrl( final String strApiEndPointUrl )
    {
        _strEndPoint = strApiEndPointUrl;
    }

    public int getCallCount( )
    {
        return _nCallCount;
    }

    public String getLastMethod( )
    {
        return _strLastMethod;
    }

    public String getLastUrl( )
    {
        return _strLastUrl;
    }

    public Map<String, String> getLastHeaders( )
    {
        return _mapLastHeaders;
    }

    public String getLastBody( )
    {
        return _strLastBody;
    }
}
