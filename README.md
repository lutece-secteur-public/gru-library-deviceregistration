# Library Device Registration

## Introduction

This library provides services to communicate with the Device Registration REST API (plugin `gru-plugin-deviceregistration`), which stores the registration tokens used to send push notifications to the mobile devices (phones, tablets) of a customer.

It purges all the devices of a customer, whatever the application which registered them (purge of the deleted identities). The API Manager, if any, must publish the `/token/purge` resource.

## Services

The main service is `fr.paris.lutece.plugins.deviceregistration.v1.web.service.DeviceRegistrationService` which provides the following method:

*  `boolean purgeCustomerRegistrations( String strCustomerId, String strConnectionId )` : purges all the registration tokens (devices) registered with the customer id or the connection id of the identity (the connection id is optional and not sent when blank), whatever the application which registered them (end point `DELETE /v1/token/purge` , no `token_issuer` ). Meant for the purge of the deleted identities. Returns false if the identity had none.

The customer id is mandatory. Errors are reported with the checked exception `fr.paris.lutece.plugins.deviceregistration.v1.web.exception.DeviceRegistrationException` , which gives the HTTP status ( `getHttpStatus( )` , 0 when the error does not come from an HTTP response) and the messages of the error response of the API ( `getErrorMessages( )` ).

This method is implemented in the rest transport `fr.paris.lutece.plugins.deviceregistration.v1.web.rs.service.DeviceRegistrationTransportRest` .

It requires an implementation of `fr.paris.lutece.plugins.deviceregistration.v1.web.service.IHttpTransportProvider` to define the HTTP transport. Two implementations of this interface are provided in the library :
 
*  `fr.paris.lutece.plugins.deviceregistration.v1.web.rs.service.HttpAccessTransport` , which uses simple requests
*  `fr.paris.lutece.plugins.deviceregistration.v1.web.rs.service.HttpApiManagerAccessTransport` , which calls endpoints through an ApiManager in order to secure requests to the API (by using tokens)


Both implementations require URL definition of the Device Registration service end point.
 
*  `apiEndPointUrl` , the URL to the Device Registration API, without the version (for instance `http://mydomain.com/site/rest/deviceregistration` ). The library adds `/v1/token/purge` .


When using `HttpApiManagerAccessTransport` , two extra parameters are required:
 
*  `accessManagerEndPointUrl` , the URL to the API manager token endpoint.
*  `accessManagerCredentials` , the credentials to access the API manager token endpoint.


## Example: purge of the deleted identities by the RIC

The purge daemon of the RIC ( `gru-plugin-identitystore` ) calls the library for the identity to delete and for each of its merged identities, then deletes the identity whatever the result (a failure is only logged).

```mermaid
flowchart TD
    subgraph RIC["RIC (gru-plugin-identitystore)"]
        A["PurgeIdentityDaemon.run()"] --> B["PurgeIdentityService.purge()<br/>expired and merged identities"]
        B --> C["PurgeIdentityService.purgeIdentityDevices()<br/>customer id + connection id"]
    end
    subgraph LIB["Library (library-deviceregistration)"]
        D["DeviceRegistrationService<br/>purgeCustomerRegistrations()"] --> E["DeviceRegistrationTransportRest<br/>URL, body, 204 / 404"]
        E --> F["HttpAccessTransport<br/>or HttpApiManagerAccessTransport"]
    end
    subgraph SRV["site-moncompte (gru-plugin-deviceregistration)"]
        G["DeviceRegistrationRest<br/>purgeRegistrationTokens()"] --> H["DeviceRegistrationService<br/>purgeDeviceRegistrations()"]
        H --> I["DeviceRegistrationHome / DAO<br/>DELETE + history, in a transaction"]
    end
    C --> D
    F -- "HTTP DELETE /v1/token/purge" --> G
```

The API answers `204` when devices were deleted (the method returns `true` ) and `404` with the status `NOT_FOUND` when the identity had none (the method returns `false` ). Any other answer, or an unreachable API, raises a `DeviceRegistrationException` .


## Configuration using Spring context

First, define the bean for the HTTP transport you want to use:
 
* set the property for the URL of the Device Registration service end point
* set other properties if using the HTTP transport `HttpApiManagerAccessTransport` 


Then, define the bean for the rest transport `DeviceRegistrationTransportRest` :
 
* as a constructor argument, refer to the bean for HTTP transport


Then, define the bean for the service `DeviceRegistrationService` :
 
* as a constructor argument, refer to the bean for rest transport


Here is an example of Spring configuration with the HTTP transport `HttpAccessTransport` :
```

<!-- library deviceregistration -->
<!-- IHttpTransportProvider declarations -->
<bean id="deviceregistration.httpAccessTransport" class="fr.paris.lutece.plugins.deviceregistration.v1.web.rs.service.HttpAccessTransport" >
    <property name="apiEndPointUrl">
        <value>${myplugin.deviceregistration.apiEndPointUrl}</value>
    </property>
</bean>

<bean id="deviceregistration.restTransport.httpAccess" class="fr.paris.lutece.plugins.deviceregistration.v1.web.rs.service.DeviceRegistrationTransportRest">
    <constructor-arg ref="deviceregistration.httpAccessTransport"/>
</bean>

<!-- DeviceRegistrationService impl -->
<bean id="deviceregistration.deviceRegistrationService" class="fr.paris.lutece.plugins.deviceregistration.v1.web.service.DeviceRegistrationService">
    <constructor-arg ref="deviceregistration.restTransport.httpAccess"/>
</bean>
                        
```


Here is an example of Spring configuration with the HTTP transport `HttpApiManagerAccessTransport` :
```

<!-- library deviceregistration -->
<!-- IHttpTransportProvider declarations -->
<bean id="deviceregistration.httpAccessTransport" class="fr.paris.lutece.plugins.deviceregistration.v1.web.rs.service.HttpApiManagerAccessTransport">
    <property name="apiEndPointUrl">
        <value>${myplugin.deviceregistration.apiEndPointUrl}</value>
    </property>
    <property name="accessManagerEndPointUrl">
        <value>${myplugin.deviceregistration.accessManagerEndPointUrl}</value>
    </property>
    <property name="accessManagerCredentials">
        <value>${myplugin.deviceregistration.accessManagerCredentials}</value>
    </property>
</bean>

<bean id="deviceregistration.restTransport.httpAccess" class="fr.paris.lutece.plugins.deviceregistration.v1.web.rs.service.DeviceRegistrationTransportRest">
    <constructor-arg ref="deviceregistration.httpAccessTransport"/>
</bean>

<!-- DeviceRegistrationService impl -->
<bean id="deviceregistration.deviceRegistrationService" class="fr.paris.lutece.plugins.deviceregistration.v1.web.service.DeviceRegistrationService">
    <constructor-arg ref="deviceregistration.restTransport.httpAccess"/>
</bean>
                        
```


You can finally access your bean in the java code as follows:
```

import fr.paris.lutece.plugins.deviceregistration.v1.web.service.DeviceRegistrationService;
...
private DeviceRegistrationService _deviceRegistrationService = SpringContextService.getBean( "deviceregistration.deviceRegistrationService" );
...
_deviceRegistrationService.purgeCustomerRegistrations( strCustomerId, strConnectionId );
                        
```


## Configuration in Java code

The service can directly be created in the Java code. Here is an example with the HTTP transport `HttpApiManagerAccessTransport` (the same mechanism can be applied for the HTTP transport `HttpAccessTransport` ).

First, define the following keys in a properties file:
```

myplugin.deviceregistration.apiEndPointUrl=http://mydomain.com/url/to/apimanager/api/deviceregistration
myplugin.deviceregistration.accessManagerEndPointUrl=http://mydomain.com/url/to/apimanager/token
myplugin.deviceregistration.accessManagerCredentials=your_private_key
                        
```


Then, add the following code in the Java code:
```

...
private static final String PROPERTY_API_ENDPOINT = "myplugin.deviceregistration.apiEndPointUrl";
private static final String PROPERTY_AM_ENDPOINT = "myplugin.deviceregistration.accessManagerEndPointUrl";
private static final String PROPERTY_AM_CREDENTIALS = "myplugin.deviceregistration.accessManagerCredentials";
...

HttpApiManagerAccessTransport httpApiManagerAccessTransport = new HttpApiManagerAccessTransport( );

httpApiManagerAccessTransport.setApiEndPointUrl( AppPropertiesService.getProperty( PROPERTY_API_ENDPOINT ) );
httpApiManagerAccessTransport.setAccessManagerEndPointUrl( AppPropertiesService.getProperty( PROPERTY_AM_ENDPOINT ) );
httpApiManagerAccessTransport.setAccessManagerCredentials( AppPropertiesService.getProperty( PROPERTY_AM_CREDENTIALS ) );

DeviceRegistrationTransportRest deviceRegistrationTransport = new DeviceRegistrationTransportRest( httpApiManagerAccessTransport );

final DeviceRegistrationService deviceRegistrationService = new DeviceRegistrationService( deviceRegistrationTransport );
...
                        
```


[Maven documentation and reports](https://dev.lutece.paris.fr/plugins/library-deviceregistration/)

 *generated by [xdoc2md](https://github.com/lutece-platform/tools-maven-xdoc2md-plugin) - do not edit directly.*
