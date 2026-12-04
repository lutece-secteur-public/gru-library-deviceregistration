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

import fr.paris.lutece.util.httpaccess.HttpAccess;
import fr.paris.lutece.util.httpaccess.HttpAccessException;
import fr.paris.lutece.util.signrequest.RequestAuthenticator;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * HttpAccess for the tests: no network, records the requests and returns scripted errors and token responses
 */
public class FakeHttpAccess extends HttpAccess
{
    private HttpAccessException _exception;
    private String _strTokenResponse;
    private HttpAccessException _tokenException;
    private int _nTokenCallCount;
    private final List<String> _listUrls = new ArrayList<>( );
    private final List<Map<String, String>> _listHeaders = new ArrayList<>( );
    private String _strLastBody;

    /**
     * Constructor, without HttpAccessService
     */
    public FakeHttpAccess( )
    {
        super( null, CustomResponseStatusValidator.getInstance( ) );
    }

    public void setException( final HttpAccessException exception )
    {
        _exception = exception;
    }

    public void setTokenException( final HttpAccessException exception )
    {
        _tokenException = exception;
    }

    public void setTokenResponse( final String strTokenResponse )
    {
        _strTokenResponse = strTokenResponse;
    }

    @Override
    public String doDeleteJSON( final String strUrl, final String strJSON, final RequestAuthenticator authenticator, final List<String> listElements,
            final Map<String, String> headersRequest, final Map<String, String> headersResponse ) throws HttpAccessException
    {
        return answer( strUrl, headersRequest, strJSON );
    }

    @Override
    public String doPost( final String strUrl, final Map<String, String> params, final RequestAuthenticator authenticator,
            final List<String> listElements, final Map<String, String> headersRequest, final Map<String, String> headersResponse )
            throws HttpAccessException
    {
        _nTokenCallCount++;
        if ( _tokenException != null )
        {
            throw _tokenException;
        }
        return _strTokenResponse;
    }

    private String answer( final String strUrl, final Map<String, String> headers, final String strBody ) throws HttpAccessException
    {
        _listUrls.add( strUrl );
        _listHeaders.add( new HashMap<>( headers ) );
        _strLastBody = strBody;

        if ( _exception != null )
        {
            throw _exception;
        }
        return "";
    }

    public int getTokenCallCount( )
    {
        return _nTokenCallCount;
    }

    public List<String> getUrls( )
    {
        return _listUrls;
    }

    public List<Map<String, String>> getHeaders( )
    {
        return _listHeaders;
    }

    public String getLastBody( )
    {
        return _strLastBody;
    }
}
