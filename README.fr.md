# Librairie Device Registration

## Introduction

Cette librairie fournit des services pour communiquer avec l'API REST Device Registration (plugin `gru-plugin-deviceregistration`), qui conserve les jetons d'enregistrement utilisés pour envoyer des notifications push vers les appareils mobiles (téléphones, tablettes) d'un usager.

Elle purge tous les appareils d'un usager, quelle que soit l'application qui les a enregistrés (purge des identités supprimées). Si un API manager est utilisé, il doit publier la ressource `/token/purge`.

## Services

Le service principal est `fr.paris.lutece.plugins.deviceregistration.v1.web.service.DeviceRegistrationService` , qui fournit la méthode suivante :

*  `boolean purgeCustomerRegistrations( String strCustomerId, String strConnectionId )` : purge tous les jetons d'enregistrement (appareils) enregistrés avec le customer id ou le connection id de l'identité (le connection id est facultatif et n'est pas envoyé s'il est vide), quelle que soit l'application qui les a enregistrés (endpoint `DELETE /v1/token/purge` , sans `token_issuer` ). Destinée à la purge des identités supprimées. Renvoie false si l'identité n'en avait aucun.

L'identifiant usager (customer id) est obligatoire. Les erreurs sont remontées par l'exception `fr.paris.lutece.plugins.deviceregistration.v1.web.exception.DeviceRegistrationException` , qui donne le statut HTTP ( `getHttpStatus( )` , 0 quand l'erreur ne vient pas d'une réponse HTTP) et les messages de la réponse d'erreur de l'API ( `getErrorMessages( )` ).

Cette méthode est implémentée par le service de transport REST `fr.paris.lutece.plugins.deviceregistration.v1.web.rs.service.DeviceRegistrationTransportRest` .

Il requiert une implémentation de `fr.paris.lutece.plugins.deviceregistration.v1.web.service.IHttpTransportProvider` pour définir le transport HTTP. Deux implémentations de cette interface sont présentes dans cette librairie :
 
*  `fr.paris.lutece.plugins.deviceregistration.v1.web.rs.service.HttpAccessTransport` , qui utilise des requêtes simples
*  `fr.paris.lutece.plugins.deviceregistration.v1.web.rs.service.HttpApiManagerAccessTransport` , qui utilise l'ApiManager pour sécuriser les requêtes à l'API (en utilisant des tokens)


Ces deux implémentations ont besoin de la définition de l'URL vers le service Device Registration.
 
*  `apiEndPointUrl` , l'URL de l'API Device Registration, sans la version (par exemple `http://mydomain.com/site/rest/deviceregistration` ). La librairie ajoute `/v1/token/purge` .


Pour utiliser `HttpApiManagerAccessTransport` , deux paramètres supplémentaires sont requis :
 
*  `accessManagerEndPointUrl` , l'URL de l'endpoint de l'API manager pour récupérer le token.
*  `accessManagerCredentials` , les credentials permettant d'accéder à l'API manager pour récupérer le token.


## Exemple : purge des identités supprimées par le RIC

Le daemon de purge du RIC ( `gru-plugin-identitystore` ) appelle la librairie pour l'identité à supprimer et pour chacune de ses identités fusionnées, puis supprime l'identité quel que soit le résultat (un échec est seulement journalisé).

```mermaid
flowchart TD
    subgraph RIC["RIC (gru-plugin-identitystore)"]
        A["PurgeIdentityDaemon.run()"] --> B["PurgeIdentityService.purge()<br/>identités expirées et fusionnées"]
        B --> C["PurgeIdentityService.purgeIdentityDevices()<br/>customer id + connection id"]
    end
    subgraph LIB["Librairie (library-deviceregistration)"]
        D["DeviceRegistrationService<br/>purgeCustomerRegistrations()"] --> E["DeviceRegistrationTransportRest<br/>URL, corps, 204 / 404"]
        E --> F["HttpAccessTransport<br/>ou HttpApiManagerAccessTransport"]
    end
    subgraph SRV["site-moncompte (gru-plugin-deviceregistration)"]
        G["DeviceRegistrationRest<br/>purgeRegistrationTokens()"] --> H["DeviceRegistrationService<br/>purgeDeviceRegistrations()"]
        H --> I["DeviceRegistrationHome / DAO<br/>DELETE + historique, en transaction"]
    end
    C --> D
    F -- "HTTP DELETE /v1/token/purge" --> G
```

L'API répond `204` quand des appareils ont été supprimés (la méthode renvoie `true` ) et `404` avec le statut `NOT_FOUND` quand l'identité n'en avait aucun (la méthode renvoie `false` ). Toute autre réponse, ou une API injoignable, lève une `DeviceRegistrationException` .


## Configuration en utilisant le contexte Spring

Premièrement, définir le bean pour le transport HTTP à utiliser :
 
* définir la propriété pour l'URL du service Device Registration
* définir les autres propriétés si le transport HTTP utilisé est `HttpApiManagerAccessTransport` 


Ensuite, définir le bean pour le transport REST `DeviceRegistrationTransportRest` :
 
* comme argument du constructeur, référencer le bean du transport HTTP


Ensuite, définir le bean pour le service `DeviceRegistrationService` :
 
* comme argument du constructeur, référencer le bean du transport REST


Voici un exemple de configuration Spring avec le transport HTTP `HttpAccessTransport` :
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


Voici un exemple de configuration Spring avec le transport HTTP `HttpApiManagerAccessTransport` :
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


Enfin, le bean est accessible dans le code Java de la manière suivante :
```

import fr.paris.lutece.plugins.deviceregistration.v1.web.service.DeviceRegistrationService;
...
private DeviceRegistrationService _deviceRegistrationService = SpringContextService.getBean( "deviceregistration.deviceRegistrationService" );
...
_deviceRegistrationService.purgeCustomerRegistrations( strCustomerId, strConnectionId );
                        
```


## Configuration dans le code Java

Le service peut être créé directement dans le code Java. Voici un exemple avec le transport HTTP `HttpApiManagerAccessTransport` (le même mécanisme s'applique pour le transport HTTP `HttpAccessTransport` ).

Premièrement, définir les clés suivantes dans un fichier de propriétés :
```

myplugin.deviceregistration.apiEndPointUrl=http://mydomain.com/url/to/apimanager/api/deviceregistration
myplugin.deviceregistration.accessManagerEndPointUrl=http://mydomain.com/url/to/apimanager/token
myplugin.deviceregistration.accessManagerCredentials=your_private_key
                        
```


Ensuite, ajouter le code suivant dans le code Java :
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
